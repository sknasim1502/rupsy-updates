# Rupsy 4.0 — Implementation Blueprint

## Product decisions

- AI provider: keep the existing Gemini integration.
- Appearance: Dark, Light, and System themes.
- Compatibility: preserve all working Rupsy 3.x features and existing user settings.
- Release: one public major release after all milestones and regression tests pass.
- Proposed release version: 4.0.0 (do not change the live update manifest until release approval).

## Repository baseline

The repository contains:
- `AutoReply/`: primary Android application.
- `RupsyAdmin/`: Android administration application.
- `server/`: Cloudflare Worker and D1 backend.
- `tools/`: repository utilities.
- `update.json`: current update metadata.

The initial upgrade branch is `rupsy-v4-development`, based on `main`.

## Architecture principles

1. Preserve the current notification listener and RemoteInput reply behavior until parity tests pass.
2. Refactor incrementally into UI, application, AI, data, service, and security modules.
3. Keep Gemini behind a small client interface so prompt logic is testable without changing providers.
4. Keep conversation memory local by default; only send the minimum relevant context required for a reply.
5. Treat contact identifiers and client-generated device IDs as untrusted input.
6. Keep API credentials and production signing material out of source control.
7. Use explicit, versioned migrations for local preferences and D1 schema changes.

## Android layers

### Presentation
- Home dashboard
- AI Studio
- Contacts
- Activity
- Settings
- Onboarding and permission education

### Application
- Reply orchestration
- Auto-reply mode resolution
- Contact rule resolution
- Duplicate suppression and cooldown
- Approval/preview workflow

### AI
- GeminiClient
- PromptBuilder
- ContextManager
- IntentClassifier
- PersonalityComposer
- ReplySafetyValidator

### Data
- Profile repository
- Contact profile repository
- Settings repository
- Local conversation memory
- Activity metadata repository

### Platform service
- NotificationListenerService
- Notification parsing
- Supported-app routing
- RemoteInput reply execution
- Service lifecycle and diagnostics

## AI request pipeline

1. Receive and normalize an eligible notification.
2. Check app enablement, global mode, contact rules, and duplicate/cooldown state.
3. Apply deterministic sensitive-data and unsupported-message guards.
4. Retrieve only relevant, permitted local context.
5. Build a prompt from the user's profile, style, language, contact instructions, and context.
6. Request a reply from the existing Gemini integration.
7. Validate output for relevance, length, safety, and unsupported commitments.
8. Route to auto-send, preview/approval, or manual-only mode.
9. Record minimal activity metadata and update local memory according to retention settings.

A low-confidence or sensitive case must not be auto-sent. AI output must not invent personal facts, promises, payment confirmations, meeting commitments, or identity claims.

## Data and privacy

- Keep message bodies out of analytics by default.
- Provide controls to disable memory, clear a conversation's memory, and clear all local memory.
- Explain that relevant message text may be transmitted to Gemini for generation.
- Never send OTPs, passwords, authentication codes, or unnecessary personal data to the AI service.
- Do not upload contact lists or message histories without a clear feature requirement and user-facing disclosure.
- Use opaque internal contact keys and avoid storing more identifiers than needed.

## Backend

Retain Cloudflare Workers and D1 unless repository inspection demonstrates a blocker.

Backend responsibilities:
- Authenticated device requests
- Request schema validation
- Per-device and global rate limiting
- Gemini request gateway and secret management
- Usage accounting
- Admin authorization
- Audit metadata and operational diagnostics

A random client-generated device ID is not authentication. Device registration must use a server-verifiable credential or another defensible enrollment mechanism. Admin privileges must be checked on every privileged server request.

## Compatibility and migration

- Preserve current app package IDs, signing continuity, and update compatibility unless a deliberate migration is approved.
- Inventory all existing SharedPreferences keys and map them to versioned settings models.
- Map existing mood presets, VIP behavior, app toggles, timer pause modes, profile text, and contact settings.
- Keep a backup/rollback path before destructive migration.
- Migration must be idempotent and must never overwrite original data until the new representation is verified.
- Preserve the current update manifest until the final signed 4.0.0 artifact is ready.

## Release gates

- All supported messaging integrations pass regression tests.
- Existing user settings survive upgrade.
- Notification access and background-service behavior are verified on supported Android versions.
- Gemini timeout, quota, malformed output, and offline behavior are handled.
- Dark, Light, and System themes pass screen and accessibility checks.
- Security review finds no exposed secrets or critical authorization gaps.
- Release APK is signed with the approved production key.
- Update metadata and release notes are verified before publishing.

## Explicit non-goals for the first 4.0 release

- Replacing Gemini with another provider.
- Uploading full conversation histories to the backend.
- Rewriting the app in a new programming language.
- Removing existing supported messaging apps.
- Enabling automatic replies for ambiguous or sensitive messages.
