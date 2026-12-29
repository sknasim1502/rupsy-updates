# Rupsy 4.0 — Development Tasks

This checklist is the working scope for one public major release. Internal milestones are used for tracking; no partial public release is planned.

## Milestone 1 — Baseline and safety

- [ ] Record current main commit and create a restorable backup.
- [ ] Inspect Android Gradle files, manifest, package IDs, and min/target SDK.
- [ ] Inventory Java classes, resources, preferences, and notification service flows.
- [ ] Inventory current Worker routes, D1 schema, and admin authorization.
- [ ] Audit tracked keystore/signing files and rotate exposed credentials if necessary.
- [ ] Document current update manifest contract.
- [ ] Establish baseline build and supported-device test matrix.

## Milestone 2 — UI foundation

- [x] Define color, typography, spacing, shape, and component tokens (initial shared palette and surface tokens).
- [x] Implement Light, Dark, and System theme selection in Settings.
- [ ] Implement primary navigation.
- [ ] Implement reusable cards, app rows, settings rows, dialogs, and empty/error states.
- [ ] Implement onboarding and permission education.
- [x] Add Home quick-access cards; full dashboard redesign remains open.
- [ ] Implement AI Studio screens.
- [ ] Implement Contacts screens.
- [x] Add local reply activity screen and local history clear action.
- [ ] Implement Settings screens.
- [ ] Redesign Rupsy Admin.

## Milestone 3 — AI engine

- [ ] Isolate existing Gemini integration behind GeminiClient.
- [ ] Implement PromptBuilder.
- [ ] Implement ContextManager with bounded context.
- [ ] Implement IntentClassifier with conservative unknown handling.
- [ ] Implement PersonalityComposer.
- [ ] Implement ReplySafetyValidator.
- [ ] Add preview/approval mode.
- [ ] Add language and response-length preferences.
- [ ] Add timeout, quota, malformed-response, and offline handling.
- [ ] Add tests for prompt construction and response validation (validator implemented; automated tests still pending).

## Milestone 4 — Compatibility and migration

- [ ] Preserve WhatsApp integration.
- [ ] Preserve WhatsApp Business integration.
- [ ] Preserve Messenger integration.
- [ ] Preserve Messenger Lite integration.
- [ ] Preserve global and app-specific modes.
- [ ] Preserve VIP, per-person, and group behavior.
- [ ] Preserve existing mood presets.
- [ ] Preserve About You profile and sample replies.
- [ ] Preserve timer pause options.
- [ ] Preserve local memory where schema-compatible.
- [ ] Implement idempotent preference migration.
- [ ] Test upgrade from the currently published app version.

## Milestone 5 — Backend and Admin

- [ ] Define versioned API contracts.
- [ ] Add server-verifiable device authentication.
- [x] Add /gen request JSON and Gemini body-shape validation; expand coverage to all endpoints.
- [x] Add per-IP minute-bucket throttle to /gen; stronger device authentication and global quota controls remain open.
- [ ] Keep Gemini credentials in server-side secrets where server-mediated.
- [ ] Review usage accounting and quota reset semantics.
- [ ] Add admin role checks to every privileged endpoint.
- [ ] Add admin audit metadata.
- [ ] Add operational health and error metrics.
- [ ] Add D1 migrations with rollback notes.

## Milestone 6 — QA and release

- [ ] Test all four messaging app integrations.
- [ ] Test notification permission denied/revoked states.
- [ ] Test service restart and process recreation.
- [ ] Test duplicate suppression and cooldown.
- [ ] Test sensitive-message non-auto-send behavior.
- [ ] Test Bangla, Banglish, and English.
- [ ] Test Dark, Light, and System themes.
- [ ] Test migration and data preservation.
- [ ] Test API authentication and rate limits.
- [ ] Test admin authorization.
- [ ] Run security review and remove tracked secrets.
- [ ] Build and verify production-signed APK.
- [ ] Prepare release notes and upgrade instructions.
- [ ] Update update.json only after final artifact and URL are verified.
- [ ] Publish Rupsy 4.0 as one major release.

## Definition of done

A task is complete only when its implementation, relevant automated/manual tests, error states, and compatibility impact are documented. A feature is not considered done merely because its screen exists.
