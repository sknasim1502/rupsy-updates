// Rupsy server (Cloudflare Worker + D1 database)
// Secrets to set in Cloudflare:  GEMINI_KEY  and  ADMIN_PASSWORD
// Database binding name:         DB
// Optional variable:             DAILY_LIMIT  (AI replies per phone per day, default 200)

const GEMINI = "https://generativelanguage.googleapis.com/v1beta/models/";
let ready = false;

async function setup(env) {
  if (ready) return;
  await env.DB.prepare(
    "CREATE TABLE IF NOT EXISTS devices (id TEXT PRIMARY KEY, model TEXT, name TEXT, ver TEXT, first_seen INTEGER, last_seen INTEGER, blocked INTEGER DEFAULT 0, msg TEXT DEFAULT '', calls_day TEXT DEFAULT '', calls INTEGER DEFAULT 0, total_calls INTEGER DEFAULT 0)"
  ).run();
  await env.DB.prepare("CREATE TABLE IF NOT EXISTS config (k TEXT PRIMARY KEY, v TEXT)").run();
  try { await env.DB.prepare("ALTER TABLE devices ADD COLUMN limit_override INTEGER").run(); } catch (e) { /* already there */ }
  await env.DB.prepare("CREATE TABLE IF NOT EXISTS fails (ip TEXT PRIMARY KEY, n INTEGER, t INTEGER)").run();
  await env.DB.prepare("CREATE TABLE IF NOT EXISTS ip_limits (ip TEXT PRIMARY KEY, bucket INTEGER NOT NULL, hits INTEGER NOT NULL DEFAULT 0)").run();
  ready = true;
}

async function getConfig(env) {
  const rows = await env.DB.prepare("SELECT k, v FROM config").all();
  const cfg = {};
  for (const r of rows.results) cfg[r.k] = r.v;
  return cfg;
}
async function setConfig(env, k, v) {
  await env.DB.prepare("INSERT INTO config (k, v) VALUES (?1, ?2) ON CONFLICT(k) DO UPDATE SET v=?2").bind(k, String(v)).run();
}
const modelOk = (m) => /^[a-z0-9.\-]{3,60}$/.test(m || "");

const json = (obj, status = 200) =>
  new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json" } });
const clean = (v, n = 60) => String(v == null ? "" : v).replace(/[\u0000-\u0009\u000b-\u001f]/g, " ").slice(0, n);
const validId = (id) => typeof id === "string" && /^[A-Za-z0-9-]{8,64}$/.test(id);

async function register(env, d) {
  const now = Date.now();
  await env.DB.prepare(
    "INSERT INTO devices (id, model, name, ver, first_seen, last_seen) VALUES (?1, ?2, ?3, ?4, ?5, ?5) " +
    "ON CONFLICT(id) DO UPDATE SET model=?2, name=?3, ver=?4, last_seen=?5"
  ).bind(d.id, clean(d.model), clean(d.name), clean(d.ver, 20), now).run();
  return env.DB.prepare("SELECT blocked, msg FROM devices WHERE id=?1").bind(d.id).first();
}

// used by /gen: only the time is updated, the phone details come from /ping
async function touch(env, id) {
  const now = Date.now();
  await env.DB.prepare(
    "INSERT INTO devices (id, model, name, ver, first_seen, last_seen) VALUES (?1, '', '', '', ?2, ?2) " +
    "ON CONFLICT(id) DO UPDATE SET last_seen=?2"
  ).bind(id, now).run();
  return env.DB.prepare("SELECT blocked, msg FROM devices WHERE id=?1").bind(id).first();
}

/**
 * Secondary abuse control for /gen. Device IDs are client-generated and are not
 * authentication, so a per-IP minute bucket limits easy quota multiplication.
 * Tune the threshold for the deployment's expected shared-network traffic.
 */
async function allowIpRequest(env, ip) {
  const bucket = Math.floor(Date.now() / 60000);
  const row = await env.DB.prepare(
    "INSERT INTO ip_limits (ip, bucket, hits) VALUES (?1, ?2, 1) " +
    "ON CONFLICT(ip) DO UPDATE SET hits=CASE WHEN ip_limits.bucket=excluded.bucket THEN ip_limits.hits+1 ELSE 1 END, bucket=excluded.bucket " +
    "RETURNING hits"
  ).bind(ip, bucket).first();
  return !!row && row.hits <= 120;
}

function same(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let r = 0;
  for (let i = 0; i < a.length; i++) r |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return r === 0;
}

export default {
  async fetch(req, env) {
    try {
      await setup(env);
      const url = new URL(req.url);
      const path = url.pathname;

      if (path === "/" ) return new Response("Rupsy server is running");

      // ---- phone says hello
      if (path === "/ping" && req.method === "POST") {
        const d = await req.json();
        if (!validId(d.id)) return json({ error: "bad id" }, 400);
        const row = await register(env, d);
        const cfg = await getConfig(env);
        return json({ blocked: !!row.blocked, message: row.msg || "", announce: cfg.announce || "", announce_id: parseInt(cfg.announce_id || "0", 10) });
      }

      // ---- AI reply through the server (the Gemini key stays here)
      if (path === "/gen" && req.method === "POST") {
        const raw = await req.text();
        if (raw.length > 3_000_000) return json({ error: { message: "too big" } }, 413);
        let d;
        try { d = JSON.parse(raw); } catch (e) { return json({ error: { message: "invalid JSON" } }, 400); }
        if (!validId(d.id) || !modelOk(d.model) || !d.body || typeof d.body !== "object"
            || Array.isArray(d.body) || !Array.isArray(d.body.contents) || d.body.contents.length === 0) {
          return json({ error: { message: "bad request" } }, 400);
        }
        const ip = req.headers.get("cf-connecting-ip") || "unknown";
        if (!await allowIpRequest(env, ip)) {
          return json({ error: { message: "Too many AI requests from this network. Try again shortly." } }, 429);
        }
        const row = await touch(env, d.id);
        if (row.blocked) return json({ error: { message: "blocked: " + (row.msg || "") } }, 403);
        const today = new Date().toISOString().slice(0, 10);
        const r = await env.DB.prepare("SELECT calls_day, calls, limit_override FROM devices WHERE id=?1").bind(d.id).first();
        const limit = r.limit_override != null ? r.limit_override : parseInt(env.DAILY_LIMIT || "200", 10);
        const cfg = await getConfig(env);
        const model = modelOk(cfg.model) ? cfg.model : d.model;
        const used = r.calls_day === today ? r.calls : 0;
        if (used >= limit) return json({ error: { message: "Daily limit reached" } }, 403);
        await env.DB.prepare("UPDATE devices SET calls_day=?2, calls=?3, total_calls=total_calls+1 WHERE id=?1")
          .bind(d.id, today, used + 1).run();
        const res = await fetch(GEMINI + model + ":generateContent", {
          method: "POST",
          headers: { "content-type": "application/json", "x-goog-api-key": env.GEMINI_KEY },
          body: JSON.stringify(d.body),
        });
        return new Response(await res.text(), { status: res.status, headers: { "content-type": "application/json" } });
      }

      // ---- admin page and its actions
      if (path === "/admin") return new Response(ADMIN_PAGE, { headers: { "content-type": "text/html; charset=utf-8" } });
      if (path.startsWith("/admin/")) {
        // too many wrong passwords from one place: wait 15 minutes
        const ip = req.headers.get("cf-connecting-ip") || "unknown";
        const nowMs = Date.now();
        const f = await env.DB.prepare("SELECT n, t FROM fails WHERE ip=?1").bind(ip).first();
        const recent = f && nowMs - f.t < 15 * 60000;
        if (recent && f.n >= 8) return json({ error: "Too many wrong passwords. Wait 15 minutes." }, 429);
        if (!env.ADMIN_PASSWORD || !same(req.headers.get("x-admin") || "", env.ADMIN_PASSWORD)) {
          await env.DB.prepare("INSERT INTO fails (ip, n, t) VALUES (?1, ?2, ?3) ON CONFLICT(ip) DO UPDATE SET n=?2, t=?3")
            .bind(ip, (recent ? f.n : 0) + 1, nowMs).run();
          return json({ error: "wrong password" }, 401);
        }
        if (f) await env.DB.prepare("DELETE FROM fails WHERE ip=?1").bind(ip).run();
        if (path === "/admin/list") {
          const today = new Date().toISOString().slice(0, 10);
          const rows = await env.DB.prepare("SELECT id, model, name, ver, first_seen, last_seen, blocked, msg, limit_override, CASE WHEN calls_day=?1 THEN calls ELSE 0 END AS today, total_calls FROM devices ORDER BY last_seen DESC LIMIT 1000").bind(today).all();
          return json({ devices: rows.results });
        }
        if (path === "/admin/set" && req.method === "POST") {
          const d = await req.json();
          if (!validId(d.id)) return json({ error: "bad id" }, 400);
          await env.DB.prepare("UPDATE devices SET blocked=?2, msg=?3 WHERE id=?1")
            .bind(d.id, d.blocked ? 1 : 0, clean(d.msg, 200)).run();
          return json({ ok: true });
        }
        if (path === "/admin/limit" && req.method === "POST") {
          const d = await req.json();
          if (!validId(d.id)) return json({ error: "bad id" }, 400);
          const v = d.limit === null || d.limit === "" || d.limit === undefined ? null : Math.max(0, Math.min(100000, parseInt(d.limit, 10) || 0));
          await env.DB.prepare("UPDATE devices SET limit_override=?2 WHERE id=?1").bind(d.id, v).run();
          return json({ ok: true });
        }
        if (path === "/admin/config") {
          if (req.method === "POST") {
            const d = await req.json();
            if (typeof d.announce === "string") {
              await setConfig(env, "announce", clean(d.announce, 500));
              await setConfig(env, "announce_id", Math.floor(Date.now() / 1000));
            }
            if (typeof d.model === "string") {
              if (d.model !== "" && !modelOk(d.model)) return json({ error: "bad model name" }, 400);
              await setConfig(env, "model", d.model);
            }
          }
          const cfg = await getConfig(env);
          return json({ announce: cfg.announce || "", announce_id: parseInt(cfg.announce_id || "0", 10), model: cfg.model || "" });
        }
        if (path === "/admin/delete" && req.method === "POST") {
          const d = await req.json();
          if (!validId(d.id)) return json({ error: "bad id" }, 400);
          await env.DB.prepare("DELETE FROM devices WHERE id=?1").bind(d.id).run();
          return json({ ok: true });
        }
      }
      return new Response("Not found", { status: 404 });
    } catch (e) {
      return json({ error: { message: "server error: " + e.message } }, 500);
    }
  },
};

const ADMIN_PAGE = `<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Rupsy admin</title>
<style>
body{font-family:system-ui,sans-serif;margin:0;background:#FFF6F5;color:#2B1517}
header{background:#C8102E;color:#fff;padding:16px}
h1{margin:0;font-size:20px}
.box{padding:14px}
.stats{display:flex;gap:10px;flex-wrap:wrap;margin-bottom:12px}
.stat{background:#fff;border-radius:12px;padding:10px 14px;box-shadow:0 1px 4px #0002}
.stat b{display:block;font-size:22px}
.card{background:#fff;border-radius:12px;padding:12px;margin-bottom:10px;box-shadow:0 1px 4px #0002}
.card.bl{background:#FFE3E3}
.row{display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap}
small{color:#7a6e71}
button{border:0;border-radius:8px;padding:8px 12px;font-size:14px;margin:6px 6px 0 0;cursor:pointer}
.red{background:#C8102E;color:#fff}.grn{background:#12B886;color:#fff}.gry{background:#e6dcde}
input{padding:10px;border-radius:8px;border:1px solid #ccc;font-size:16px;width:100%;box-sizing:border-box;margin:8px 0}
</style></head><body>
<header><h1>Rupsy admin</h1></header>
<div class="box" id="app"></div>
<script>
const app=document.getElementById('app');
let pw=sessionStorage.getItem('pw')||'';
function el(t,c,x){const e=document.createElement(t);if(c)e.className=c;if(x!=null)e.textContent=x;return e}
function ago(ms){const s=Math.floor((Date.now()-ms)/1000);if(s<90)return 'now';if(s<5400)return Math.round(s/60)+' min ago';if(s<172800)return Math.round(s/3600)+' hours ago';return Math.round(s/86400)+' days ago'}
async function api(path,body){
  const r=await fetch(path,{method:body?'POST':'GET',headers:{'x-admin':pw,'content-type':'application/json'},body:body?JSON.stringify(body):undefined});
  if(r.status===401){sessionStorage.removeItem('pw');pw='';login('Wrong password');throw new Error('401')}
  return r.json()}
function login(msg){
  app.textContent='';
  app.append(el('p',null,msg||'Type the admin password'));
  const i=el('input');i.type='password';app.append(i);
  const b=el('button','red','Open');b.onclick=()=>{pw=i.value;sessionStorage.setItem('pw',pw);load()};app.append(b)}
async function load(){
  let d;try{d=await api('/admin/list')}catch(e){return}
  const list=d.devices,now=Date.now();
  app.textContent='';
  const st=el('div','stats');
  const add=(n,t)=>{const s=el('div','stat');s.append(el('b',null,n),el('small',null,t));st.append(s)};
  add(list.length,'phones');
  add(list.filter(x=>now-x.last_seen<86400000).length,'active in 24 hours');
  add(list.filter(x=>now-x.last_seen<7*86400000).length,'active in 7 days');
  add(list.filter(x=>x.blocked).length,'blocked');
  add(list.reduce((a,x)=>a+x.today,0),'AI replies today');
  app.append(st);
  for(const x of list){
    const c=el('div','card'+(x.blocked?' bl':''));
    const r=el('div','row');r.append(el('b',null,(x.model||'Unknown phone')+(x.name?'  ('+x.name+')':'')),el('small',null,'v'+x.ver));c.append(r);
    c.append(el('small',null,'Last seen '+ago(x.last_seen)+'  |  First seen '+new Date(x.first_seen).toLocaleDateString()+'  |  AI today '+x.today+', total '+x.total_calls));
    c.append(document.createElement('br'));
    c.append(el('small',null,'ID '+x.id.slice(0,8)));
    if(x.blocked&&x.msg){c.append(document.createElement('br'));c.append(el('small',null,'Message: '+x.msg))}
    c.append(document.createElement('br'));
    const b=el('button',x.blocked?'grn':'red',x.blocked?'Unblock':'Block');
    b.onclick=async()=>{let m='';if(!x.blocked){m=prompt('Message the user will see (can be empty):','The developer has stopped this app.')||''}
      await api('/admin/set',{id:x.id,blocked:!x.blocked,msg:m});load()};
    const dl=el('button','gry','Delete');dl.onclick=async()=>{if(confirm('Remove this phone from the list?')){await api('/admin/delete',{id:x.id});load()}};
    c.append(b,dl);app.append(c)}
  const rf=el('button','gry','Refresh');rf.onclick=load;app.append(rf)}
if(pw)load();else login();
</script></body></html>`;
