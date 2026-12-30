# Rupsy 4.0 — Builder Handover Report

Date: 2026-12-30
Target branch: `rupsy-v4-development`
Repository: `sknasim1502/rupsy-updates`

## Scope and release boundary

All changes in this handover were committed to `rupsy-v4-development` only. The builder did not merge to `main`, deploy the Cloudflare Worker, create a GitHub Release or tag, or modify `update.json`. Version code/name remain 31 / 3.3. Publishing remains Claude's responsibility after the owner explicitly approves.

## Changes made in this pass

| File | Change |
|---|---|
| `AutoReply/RELEASE_NOTES.txt` | Set content to exactly one line: `Rupsy Version 4.0`. |
| `.github/workflows/release.yml` | Removed `workflow_dispatch`; release workflow is now triggered only by pushes to `main` matching its existing path filter. |
| `.github/workflows/rupsy-v4-ci.yml` | Added `lintDebug` for AutoReply and RupsyAdmin before their debug builds. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/Gemini.java` | Enforced `apni` on the first reply to every person; after that, `tumi` is allowed only when requested or Friendly / Close friend is selected; prohibited `tui`; removed romantic/sexual generation from close-contact prompt. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/MainActivity.java` | Added per-contact "Ask me first (approve before sending)" option for people and groups; shows Approval state. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/ApproveReceiver.java` | Reads optional inline edited text from notification RemoteInput. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/ReplyService.java` | Added Approve / Edit / Skip / Pause actions to approval notification; validates approved or edited reply before sending; keeps a draft if edit text is blank. |
| `docs/RUPSY_4_IMPLEMENTATION_STATUS.md` | Replaced stale status with current implemented, incomplete, backend-audit, and NOT TESTED items. |
| `docs/RUPSY_4_HANDOVER_REPORT.md` | This handover report. |

Earlier branch changes remain in place, including the shared theme palette, theme selection, Home quick access and search, Activity screen, ReplySafety, Worker `/gen` validation and IP throttle, and the development CI workflow.

## Key findings / risks

### Android
- Existing minSdk 26, applicationId, versionCode 31, versionName 3.3, and signing configuration were not changed.
- The approval flow uses an in-memory draft map in the notification listener service. A service/process restart can lose a pending draft; this needs device testing and possibly durable draft storage.
- Inline notification RemoteInput behavior can vary by Android version and messaging app. It is not verified on a phone.
- Approval / edit mode is now reachable from the contact action menu, but the full dedicated Contacts screen and per-contact profile editor are not implemented.
- The current Activity screen displays locally stored reply logs; `Store.log` currently retains message input and output locally. Confirm privacy/retention expectations before release.
- The app's existing partner/close-contact labels and other older UI wording should be reviewed for consistency with the updated safe prompt behavior.

### Backend
- Existing `devices`, `config`, and `fails` tables are created with `CREATE TABLE IF NOT EXISTS`; existing rows are not deliberately deleted.
- The current `ALTER TABLE devices ADD COLUMN limit_override` catches all errors, not only duplicate-column errors. A versioned migration with verification and rollback notes remains necessary.
- `ip_limits` has no cleanup/retention process and may grow over time.
- Admin routes use the `x-admin` header and a failed-password lock (8 failures within 15 minutes per IP). There is no audit-log integration yet.
- Device IDs are client-generated and do not authenticate a device. The IP throttle is only secondary abuse mitigation.
- Worker code does not intentionally log message bodies, but `/gen` forwards request content to Gemini. Payload minimization and user-facing disclosure still need review.
- Some malformed JSON on routes other than `/gen` can fall through to generic 500 handling. Route-specific 400 validation remains open.
- Worker was not deployed.

### Signing / secrets
- No Gemini key or admin password was added to source, docs, or APK configuration.
- The existing repository signing setup was left unchanged as instructed. Claude must verify the distributed APK certificate before any release signing or key migration decision.

## Verification

- Earlier CI run 52563563516 succeeded for both debug APK builds and artifact upload. It predates the latest approval-flow and lint-workflow changes.
- The development CI workflow now runs lint for both Android projects before building. The result of the new lint-enabled run was not verified at the time of this report.
- No real Android device was available for testing. Every item in the device checklist is **NOT TESTED on device**.
- No production APK was built or published.

## Remaining work for Claude / next builder

1. Inspect the complete diff against `main` and re-read all changed Java files.
2. Confirm the latest development CI run: AutoReply lint, RupsyAdmin lint, AutoReply build, RupsyAdmin build.
3. Fix every lint `NewApi` / `InlinedApi` issue; confirm minSdk remains 26.
4. Complete full Home, AI Studio, Contacts, Settings, Activity, and Admin UI redesign.
5. Complete per-contact relationship/tone/language/notes profile model and prompt integration.
6. Add/verify unit tests for safety, prompt construction, and approval flow.
7. Complete Worker authorization review, D1 versioned migration plan, retention/monitoring, and Admin error handling.
8. Run owner-phone checklist, including upgrade over Rupsy 3.3 and Realme battery/background behavior. Record results honestly.
9. Verify the currently distributed APK signing certificate and signing continuity.
10. Only after owner approval: deploy Worker if required, set versionCode 32 / versionName 4.0, prepare production artifact, update `update.json`, merge/publish using Claude's release process.

## Device checklist

All items below are **NOT TESTED on device**:
- Fresh install and upgrade over 3.3.
- WhatsApp / WhatsApp Business / Messenger / Messenger Lite replies.
- Screen-off/background replies.
- VIP, groups, pause timers, and pause-after-manual-reply.
- Memory behavior.
- Approval / edit / skip notifications.
- No internet, Gemini errors, and rate-limit behavior.
- Light / Dark / System theme.
- Realme battery restrictions and listener reconnection.

## Handover instruction

The owner should now hand this development branch to Claude for final code review and publishing preparation. Do not publish until the owner explicitly says: "publish koro".
