Rupsy server (Cloudflare Worker + D1)
- worker.js : the whole server. Paste it into a Cloudflare Worker.
- Binding   : D1 database, variable name DB
- Secrets   : GEMINI_KEY, ADMIN_PASSWORD
- Optional  : DAILY_LIMIT (AI replies per phone per day, default 200)
- Pages     : /  (status)   /admin  (list of phones, block / unblock)
The server stores only: random id, phone model, device name, app version, first/last seen, AI counts.
It never stores chat messages.
