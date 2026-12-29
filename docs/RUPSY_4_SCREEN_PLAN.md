# Rupsy 4.0 — Screen-by-Screen UI Plan

## Design system

- Visual direction: premium, minimal, calm AI assistant.
- Themes: Light, Dark, and System.
- Accent: bright azure blue; use semantic colors for success, warning, and error.
- Use consistent spacing, typography, rounded surfaces, clear focus states, and accessible contrast.
- Avoid decorative complexity that competes with the main Auto Reply status.
- Build reusable components for status cards, app rows, settings rows, empty states, and error states.

## Navigation

Five primary destinations:
1. Home
2. AI Studio
3. Contacts
4. Activity
5. Settings

Use a clear bottom navigation pattern on compact screens. Preserve Android back behavior and restore the previous screen state where practical.

## Screen 1 — Splash and onboarding

### Splash
- Rupsy brand mark and app name.
- Initialize preferences and service state.
- Route existing users directly to Home after checks.

### Onboarding
- Explain what Rupsy does.
- Explain supported messaging apps.
- Explain notification access and RemoteInput limitations.
- Explain AI processing and Gemini data transmission.
- Offer About You profile setup.
- Allow skipping optional personalization.
- Never imply that notification access is harmless or that every message is guaranteed to be replied to.

## Screen 2 — Home

### Header
- Greeting and profile shortcut.
- Settings shortcut.

### Main status card
- Global Auto Reply ON/OFF.
- Service/permission state.
- Pause and resume.
- Existing timer pause choices (1 hour, 3 hours, until morning) retained.

### Messaging apps
- WhatsApp
- WhatsApp Business
- Messenger
- Messenger Lite

Each row shows enabled state, permission/service readiness where detectable, and a route to app-specific settings.

### Summary
- Replies today
- Active configured contacts
- Skipped messages
- Errors

Use counts and metadata only; do not expose private message content on the dashboard.

## Screen 3 — AI Studio

### About You
- Existing profile text.
- Preferred language.
- Work/study and other optional self-description fields.
- User-authored sample replies.

### Personality
- Friendly
- Close friend
- Funny
- Professional
- Caring
- Custom

Preserve existing mood presets and map them to the new presentation.

### Reply preferences
- Short, Medium, Detailed.
- Bangla, Banglish, English, Auto.
- Emoji preference.
- Formality and warmth controls.

### Instructions
- Custom instructions.
- Topics to avoid.
- Frequently used phrases.
- Example replies.

### Preview
- Local sample input.
- Generate a preview through Gemini.
- Clearly label preview as unsent; never trigger a messaging-app reply from this screen.

## Screen 4 — Contacts

- List configured contacts and groups.
- Search and filter.
- Per-contact enable/disable.
- Relationship category.
- Reply mode: Default AI, Custom AI, Approval, Manual only.
- Preferred language and style.
- Contact-specific instructions.
- Memory on/off and clear-memory action.
- Existing VIP and per-person/group behavior retained.

Avoid requesting broad contact permissions if notification-derived identifiers are sufficient. Explain what identifier is used and why.

## Screen 5 — Activity

- Reply status timeline.
- Filters by app, date, and outcome.
- Outcomes: sent, preview required, skipped, failed.
- Explain skip/failure reasons without exposing unnecessary message text.
- Clear local activity history.
- Provide a privacy-conscious retention setting.

## Screen 6 — Settings

### General
- App language
- Theme: Light, Dark, System
- Notifications

### Auto Reply
- Global and app-specific modes
- Cooldown and duplicate handling
- Existing pause settings

### Privacy
- Gemini processing disclosure
- Memory controls
- Clear individual or all memory
- Clear activity history

### AI
- Gemini connection state
- Existing API configuration flow, preserving secure handling
- Usage status

### Service
- Notification access status
- Service health and diagnostics
- Troubleshooting guidance

### About
- App version
- Update status
- Support and legal/privacy information

## Screen 7 — Rupsy Admin

- Overview of registered and active devices.
- Version distribution.
- Usage overview.
- Device details and status.
- Block/unblock with server-side authorization.
- Device limits.
- Announcements and announcement history.
- Admin audit log.
- Error and service health overview.

Do not expose user message content in admin analytics.

## UI acceptance criteria

- All screens support Light, Dark, and System theme.
- Text remains readable with large font settings.
- Touch targets are accessible.
- Loading, empty, offline, permission-denied, and error states exist.
- Navigation state is stable across rotation and process recreation where applicable.
- Existing functionality remains reachable without hidden or removed controls.
