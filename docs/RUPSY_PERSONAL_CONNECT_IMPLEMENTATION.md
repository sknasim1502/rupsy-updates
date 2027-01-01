# Rupsy Personal Connect — Implementation Note

Date: 2027-01-01
Repository: `sknasim1502/rupsy-updates`
Branch: `rupsy-v4-development`

## User goal

Provide a Personal WhatsApp assistant experience inside Rupsy: a dedicated connection screen, AI-assisted replies, and safe controls. The intended experience is an assistant layer around the official WhatsApp app, not a replacement WhatsApp client.

## Implemented in this pass

- Added `ConnectActivity` as a dedicated Rupsy Connect screen.
- Added a Home quick-access entry for Rupsy Connect.
- Registered the screen in the Android manifest.
- The screen reports Android notification-listener access, listener connection state, AI readiness, and the existing WhatsApp app toggle.
- The screen provides shortcuts to Android Notification Access settings and to open the official WhatsApp app.
- The screen explains the actual limits of notification-based integration and the AI privacy boundary.
- Reuses the existing `ReplyService`, per-app WhatsApp switch, and notification Reply Action implementation. No second WhatsApp protocol client was introduced.

## What this does not do

- It does not sign in to a personal WhatsApp account using QR or credentials.
- It does not create a full WhatsApp inbox or browse the complete WhatsApp chat database.
- It does not guarantee a Reply Action on every WhatsApp notification.
- It does not add a new Android overlay permission or a custom always-on-top floating window. Existing approval replies continue to use Android's high-priority notification with Approve, Edit, Skip, and Pause actions.
- It does not bypass WhatsApp protections, reverse-engineer private protocols, scrape WhatsApp Web, or use Accessibility to automate the WhatsApp UI.
- It does not add the proposed general-purpose Task Center or arbitrary task execution engine.
- It does not add the proposed generated 3D icon/image asset pack yet.

## Supported technical model

1. User grants Android Notification Access to Rupsy.
2. Existing `ReplyService` receives notification events from supported apps.
3. Rupsy processes only the content Android exposes in the notification.
4. Existing AI reply and safety checks run.
5. If a notification includes a supported Reply action, the existing Android `RemoteInput` path may send the reply.
6. If the user chooses the existing approval mode, Rupsy shows a high-priority notification with review actions.

The Android platform and WhatsApp notification settings determine what content and actions are available. Hidden previews, missing Reply actions, expired notifications, battery restrictions, and OS behavior can prevent processing or sending.

## Privacy and safety

- Do not collect WhatsApp passwords, OTPs, QR login sessions, or session tokens.
- Do not claim that Rupsy can read all personal WhatsApp chats.
- Keep existing secret and sensitive-message checks in place.
- AI processing may send permitted notification text to the configured AI service. The app must disclose this clearly and respect the user's selected AI/privacy settings.
- Avoid automatic replies for authentication secrets, financial commitments, orders, bookings, or other sensitive cases unless a safe, explicit user-approved flow exists.

## Recommended next implementation stages

### Stage 2 — Popup and reply experience
- Refine the existing approval notification into a consistent Rupsy-branded review experience.
- Add a clear notification channel explanation and per-contact preview/approval preference.
- Keep Android system notification actions as the supported reply mechanism; do not promise a guaranteed overlay.

### Stage 3 — Task Center
- Build a local task/reminder model with explicit user-created tasks, schedule, enable/pause, history, and cancellation.
- Start with reminders and existing safe reply schedules.
- Do not let AI independently execute arbitrary actions. Require explicit user confirmation for messages, external actions, or anything with financial, account, or personal consequences.
- Use Android-supported scheduling and document exact-alarm / battery constraints.

### Stage 4 — Visual asset system
- Create a consistent Rupsy icon family (3D glass / glossy style) for Connect, AI, Tasks, Activity, and Settings.
- Add optimized Android drawable assets with light/dark contrast checks and accessibility labels.
- Preserve the existing launcher logo unless the owner separately approves replacing it.

## Verification and release boundary

- The code changes are committed only to `rupsy-v4-development`.
- No merge, release, tag, update.json edit, Worker deployment, or publication was performed.
- CI and real-device testing must be checked before treating this as complete.
- Claude remains the designated final reviewer/publisher; do not publish until the owner explicitly authorizes it.
