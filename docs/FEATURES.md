# Tele iOS — Feature Inventory

This inventory combines repository path evidence with requirements and status explicitly reported by the project owner. It is not a claim that every behavior has been independently runtime-tested.

## Identity and foundation
- Product name: Tele iOS.
- Android Telegram client based on Nagram X Turbo.
- Package identity reported for the project: `com.teleios.mod`.
- Current GitHub branches observed: `dev`, `tele-ios`.

## UI and visual direction
- iOS-inspired Android interface.
- Main chat-list header built around separate floating capsules; source areas include `MainHeaderConfig` and `MainHeaderCapsulesView`.
- Chat header visual work is part of the project's iOS-style UI scope; exact current implementation paths and final call graph require a focused source audit.
- Glass/blur visual utilities exist under `org/telegram/utils/glass/` and related UI components.
- Avatar corner customization has an upstream/recent feature commit in the repository history; distinguish inherited NagramX Turbo functionality from Tele iOS-specific changes before attributing it.

## Status Bar
- Custom iOS-inspired Status Bar with configuration, controller, state provider, overlay, renderer, and settings screen.
- Owner reports that most visual items have been corrected.
- **Known remaining issue:** cellular signal icon always appears empty. Do not mark complete until actual Android signal data is traced through the provider and rendered correctly on a physical device.
- Other requirements previously specified: accurate battery fill with percentage inside battery icon, Wi-Fi with three arcs, refined system icons, slightly larger 4G indicator, and optional bold clock. Verify the current code and settings before assuming each is present.

## Message bookmark
- Source areas: `ChatMessageCell.java`, `BookmarksHelper.kt`, bookmark manager/activity classes.
- Owner reports bookmark UI and behavior have been fixed.
- Expected behavior: button beside eligible incoming messages only; tap forwards the message to the current account's Saved Messages; no custom bookmark button in Saved Messages; visual button is a compact circular glass-style control.
- Preserve existing size/design unless explicitly requested.

## Jalali calendar
- Source areas: `JalaliDateHelper.kt`, `PersianDate.java`, `PersianDateFormat.java`.
- Owner reports Jalali calendar has been implemented correctly.
- Expected formatting when enabled:
  - English app language: Latin numerals and English transliteration for month, e.g. `شنبه، 21 Azar`.
  - Persian app language: Persian numerals and Persian month, e.g. `شنبه، ۲۱ آذر`.
  - Weekday names remain Persian in both app languages.
- OFF should preserve existing Gregorian date separators.

## Hidden chats and hidden accounts
- Relevant source paths exist (see ARCHITECTURE.md and FILE_MAP.md).
- The project previously scoped PIN-protected hidden chat/account behavior. Confirm current user-facing scope and current implementation before making claims; features may have changed during cleanup.

## Other inherited Turbo/Nekogram functionality
Tele iOS is a fork, so many features visible in the repository may be inherited rather than newly authored for Tele iOS. Use commit ancestry and diffs to classify them. Do not attribute every existing Turbo setting or helper to Tele iOS.

## Abandoned or deferred ideas
- Contact-change notifications were considered and then explicitly deferred by the owner due implementation complexity. Do not treat this as an active requirement or reintroduce it without a new request.

## Final QA focus reported by owner
- Cellular signal indicator root-cause fix.
- Regression testing of bookmark and Saved Messages exclusion.
- Jalali date formatting across language modes and boundaries.
- Startup/lifecycle stability and general crash testing.
