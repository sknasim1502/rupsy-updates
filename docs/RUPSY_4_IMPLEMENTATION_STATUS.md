# Rupsy 4.0 — Implementation Status

Last updated: 2026-12-29

## Implemented on `rupsy-v4-development`

- Added the Rupsy 4.0 architecture, screen plan, and development checklist.
- Updated the shared Android visual palette to Azure Blue with revised light/dark surface colors.
- Set Azure Blue as the default accent for new installations while preserving saved accent selections.
- Added System / Light / Dark theme controls to Settings using the existing theme preference.
- Added Home quick-access cards for AI Studio (existing About You screen), Reply Activity, and Settings.
- Added a local Reply Activity screen with a user-triggered clear-history action.
- Added a final outgoing AI reply validator for empty output, authentication-secret wording, and explicit payment/order/booking commitments; held replies are not auto-sent.
- Added JSON/body shape validation to the Worker `/gen` endpoint.
- Added a secondary per-IP minute-bucket throttle to `/gen` (120 requests per IP per minute). This is an abuse mitigation, not strong device authentication.
- Added a GitHub Actions development workflow to build the AutoReply and RupsyAdmin debug APKs on pushes to this branch and on pull requests.

## Not yet complete

- Full Home, AI Studio, Contacts, Activity, and Settings screen redesign (the theme, quick-access, and Activity foundations are in place; the full visual overhaul remains open).
- Contact-specific profile model and expanded personalization controls.
- Full intent/context/personality engine refactor and reply preview UX.
- Strong device enrollment/authentication and full backend authorization review.
- Admin UI redesign and audit-log integration.
- D1 schema migration strategy and operational monitoring.
- Full Android regression, accessibility, security, and upgrade testing.
- Production signing and final 4.0.0 release packaging.

## Verification status

The source changes have been committed to this branch. GitHub Actions run 52563563516 completed successfully on 2026-12-29: both the AutoReply app and RupsyAdmin debug APK build steps passed, and the development APK artifact was uploaded. This verifies compilation in CI only; it does not replace device regression, upgrade, security, accessibility, or production-signing tests. No APK is declared production-release-ready.

## Signing caution

The current app Gradle configuration references a repository-tracked debug keystore with the standard Android debug credentials. Do not remove or replace signing material until the signing certificate of the currently distributed APK has been checked. Changing the signing certificate can prevent in-place upgrades for existing users. If the published app uses this certificate, preserve continuity while planning a secure migration; otherwise move production signing to protected GitHub/CI secrets and remove debug signing material from tracked source.
