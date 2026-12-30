# Rupsy 4.0 — Visual Design Report

Date: 2026-12-30
Repository: `sknasim1502/rupsy-updates`
Branch: `rupsy-v4-development`

## Scope

This pass makes visual-only improvements to the existing programmatic Android UI. No XML layouts, new dependencies, images, or vector assets were added. Existing app icon/logo artwork was not changed. No notification, reply, memory, VIP, pause, away timer, approval, update, server, or signing logic was intentionally changed.

## Design system

### Palette

The user app continues to resolve its palette through `Ui.init(Activity)` according to the existing Light / Dark / System preference and saved accent:

| Token | Light | Dark |
|---|---|---|
| Page | `#F2F8FC` | `#08131D` |
| Card | `#FFFFFF` | `#122331` |
| Main text | `#102331` | `#EAF4FA` |
| Secondary text | `#718391` | `#A4B6C4` |
| Accent | Saved accent palette; Azure default | Saved accent palette; lighter accent variant |
| Alt surface | `#E8F2F8` | `#1A3040` |
| Border | `#D6E3EC` | `#294456` |
| Success | `#16845B` | `#45C99A` |
| Warning | `#B86B00` | `#FFC078` |
| Danger | `#CC3D55` | `#FF7185` |

Legacy saved accent choices remain supported. No saved accent migration was made.

### Spacing, radii and typography

- Spacing tokens: 4 / 8 / 12 / 16 / 24 dp.
- Card radius: 20 dp; control radius: 14 dp.
- Minimum touch token: 48 dp.
- Main screen headings: 28 sp; section labels: 12 sp; normal body copy: 13–16 sp.
- Reusable `Ui.panel()` and `Ui.label()` helpers were added for consistent surfaces and section labels.
- Small decorative/metadata text remains in some older UI components and needs a complete accessibility pass.

## Files changed in this design pass

| File | Visual change |
|---|---|
| `AutoReply/app/src/main/java/com/myapp/autoreply/Ui.java` | Added semantic surface/status colors, spacing/radius/touch tokens, reusable panel and section-label helpers. Existing public/package helper signatures remain unchanged. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/MainActivity.java` | Improved Home section hierarchy, quick-card detail readability, people-search accessibility description, and ON/OFF control description. Existing dashboard and controls remain. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/ActivityActivity.java` | Refined Activity title, section label, card elevation/radius, and empty-state copy. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/SettingsActivity.java` | Refined heading hierarchy, theme-selector touch height, settings row surface/elevation/minimum height, and navigation descriptions. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/MoodActivity.java` | Added clearer AI Studio/contact hierarchy and improved custom-style editor surface. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/ProfileActivity.java` | Refined AI Studio title/section label and expanded About You editor surface. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/DiagnosticsActivity.java` | Improved health-check hierarchy, readable status cards, and event section label. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/KeepAliveActivity.java` | Refined guide heading and raised card visual hierarchy. |
| `AutoReply/app/src/main/java/com/myapp/autoreply/UpdateActivity.java` | Refined update heading and status card. |
| `RupsyAdmin/app/src/main/java/com/myapp/rupsyadmin/MainActivity.java` | Reworked Admin palette to match Rupsy Azure surfaces, added system-light/dark palette selection, updated card/input surfaces and touch/accessibility descriptions, and made system bar icon contrast follow system theme. |

## Assets

- No new image, vector, or font assets.
- Existing logo and launcher assets were left unchanged.
- No new dependencies.

## Known limitations / remaining design work

- This is a visual foundation and polish pass, not a full screen-by-screen redesign of every item in `RUPSY_4_SCREEN_PLAN.md`.
- Home dashboard layout remains the existing programmatic layout; no full responsive bottom-navigation architecture was added.
- Contact management still uses the existing list/action dialogs. No new dedicated contact detail screen was added.
- AI Studio still uses the existing About You and Mood screens; no new preview screen or new personalization fields were added.
- Admin now follows the device's system Light/Dark setting, but does not have a separate in-app System/Light/Dark selector.
- Some older screens still contain local hard-coded colors and need a full token migration.
- Accessibility descriptions and touch targets need a screen-by-screen audit; no claim is made that every icon or control now meets the 48 dp / description target.
- No screenshots were captured or rendered in this pass.

## Verification

- Changes were committed only to `rupsy-v4-development`.
- The first lint-enabled CI run (52674878016) failed because several UI source edits contained accidental literal `\\n` sequences between Java statements. Those formatting errors were corrected in the development branch and checked for the affected statement patterns.
- A fresh lint/build run for the corrected head has not yet been confirmed. Do not treat the earlier failed run as a successful build.
- No phone or tablet testing was performed: **NOT TESTED on device**.
- Small 360 dp screens, landscape orientation, large font scaling, and rotation are **NOT TESTED on device**.
- Light, Dark, and System appearance are **NOT TESTED on device**.
- Existing features must be regression-tested by Claude and on the owner's phone before publication.

## Release boundary

- No changes to `main`, `update.json`, release workflow, signing files, applicationId, versionCode, versionName, or release tags were made in this design pass.
- `AutoReply/RELEASE_NOTES.txt` remains exactly `Rupsy Version 4.0`.
- No release was created and nothing was published.
