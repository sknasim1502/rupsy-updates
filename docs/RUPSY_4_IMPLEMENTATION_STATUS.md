# Rupsy 4.0 — Implementation Status

Last updated: 2026-12-30

## Implemented on `rupsy-v4-development`

- Added the Rupsy 4.0 architecture blueprint, screen plan, development checklist, and this status report.
- Updated the shared Android visual palette to Azure Blue with revised light/dark surface colors.
- Set Azure Blue as the default accent for new installations while preserving saved accent selections.
- Added System / Light / Dark theme controls to Settings using the existing theme preference.
- Added Home quick-access cards for AI Studio (existing About You screen), Reply Activity, and Settings.
- Added a dedicated Rupsy Connect screen for the existing Personal WhatsApp notification-based assistant integration, with notification-access status, WhatsApp app toggle, listener/AI status, and privacy/limitations guidance. This is not a full WhatsApp client or QR-login feature.
- Added Home people search with filtering and automatic expansion of app lists while searching.
- Added a local Reply Activity screen with timestamps and a user-triggered clear-history action.
- Added a final outgoing AI reply validator for empty output, authentication-secret wording, and explicit payment/order/booking commitments.
- Added a per-contact "Ask me first" mode to the contact action menu; existing approval notifications now support Approve, inline Edit, Skip, and Pause.
- Added a safety check before sending an approved or edited draft.
- Updated Gemini address rules: first contact uses polite "apni"; "tumi" only when requested or when Friendly / Close friend is selected; "tui" is prohibited.
- Updated the close-contact prompt so it does not generate romantic or sexual content.
- Added JSON/body shape validation to the Worker `/gen` endpoint.
- Added a secondary per-IP minute-bucket throttle to `/gen` (120 requests per IP per minute). This is abuse mitigation, not strong device authentication.
- Added a GitHub Actions development workflow to lint and build the AutoReply and RupsyAdmin debug APKs.
- Restricted the release workflow trigger to pushes to `main`; removed manual workflow dispatch from the development branch.
- Set `AutoReply/RELEASE_NOTES.txt` to the requested single line: `Rupsy Version 4.0`.

## Not yet complete

- Full Home, AI Studio, Contacts, Activity, and Settings redesign; current work is a foundation and partial Home/contact improvements, not the full screen plan.
- A visual design foundation and partial polish pass is documented in `docs/RUPSY_4_DESIGN_REPORT.md`; full responsive/navigation redesign and a complete token/accessibility migration remain incomplete.
- Full per-contact profile model (relationship, tone, language, notes) and use of those fields in the Gemini prompt.
- Full AI Studio controls, local preview experience, and prompt/context engine refactor.
- Contact list filtering by VIP / groups / paused / app and dedicated per-contact settings screen.
- Complete Admin app redesign and robust 401 / 429 / offline error UX.
- Backend device enrollment/authentication. Device IDs remain client-generated and are not authentication.
- Full authorization review of all Worker endpoints, audit logging, operational metrics, and D1 migration scripts/rollback strategy.
- Cleanup/retention strategy for the `ip_limits` table.
- Automated unit tests for prompt construction, approval flow, and safety validation.
- Full accessibility, security, regression, and upgrade testing.
- Production release packaging and publication (reserved for Claude after owner approval).

## Backend audit notes

- Existing `devices`, `config`, and `fails` tables are created with `CREATE TABLE IF NOT EXISTS`; the existing data is not intentionally dropped by current setup.
- The Worker adds `devices.limit_override` using an ALTER TABLE attempt and catches any error. This can hide errors other than "column already exists"; a proper versioned migration is still needed.
- The new `ip_limits` table has no cleanup/retention process yet.
- Admin routes are guarded by the `x-admin` header and a per-IP failed-password lock (8 failures in 15 minutes). There is no admin audit-log table/integration yet.
- Device IDs are client-generated; the per-IP throttle is not a substitute for device authentication.
- Worker code does not intentionally log message bodies, but `/gen` forwards the supplied Gemini request body to Google's API. Privacy disclosure and payload minimization still need review.
- Malformed JSON on some routes may currently fall through to a generic 500 response rather than a route-specific 400.

## Verification status

- Previous CI run 52563563516 (2026-12-29) passed both debug APK builds and uploaded the development artifact. That run predates the latest approval-flow and lint-workflow changes.
- The development CI workflow now includes `lintDebug` for both apps before building. The new workflow result has not yet been verified in this handover.
- No phone/device testing has been performed. All real-device items remain **NOT TESTED on device**.
- No claim is made that the branch is production-release-ready.

## Device checklist — all NOT TESTED on device

- Fresh install — NOT TESTED on device.
- Upgrade over Rupsy 3.3 — NOT TESTED on device.
- WhatsApp replies — NOT TESTED on device.
- WhatsApp Business replies — NOT TESTED on device.
- Messenger replies — NOT TESTED on device.
- Messenger Lite replies — NOT TESTED on device.
- Screen-off/background replies — NOT TESTED on device.
- VIP while global Rupsy is OFF — NOT TESTED on device.
- Group default OFF and group settings — NOT TESTED on device.
- Pause timers and pause-after-manual-reply — NOT TESTED on device.
- Local memory — NOT TESTED on device.
- Approval / edit / skip notifications — NOT TESTED on device.
- No-internet and Gemini error handling — NOT TESTED on device.
- Light / Dark / System theme switching — NOT TESTED on device.
- Realme battery restrictions / background behavior — NOT TESTED on device.

## Compatibility and signing cautions

- App `applicationId`, minSdk 26, versionCode 31, versionName 3.3, and existing signing configuration were not changed.
- The app Gradle file still references the repository's existing `my.keystore` and debug credentials. Do not change it until Claude checks the currently distributed APK certificate and upgrade continuity.
- Do not merge this branch, update `update.json`, deploy the Worker, create a release/tag, or publish until Claude completes final review and the owner explicitly approves publication.
