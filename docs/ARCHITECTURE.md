# Tele iOS — Architecture Map

## Application layers

```text
Android platform / Telegram core
        |
        +-- Activity lifecycle, permissions, telephony, battery, system services
        |
Telegram UI and message model
        |
        +-- Chat list / dialogs / chat screen / message cells
        +-- Settings activities and localization resources
        |
Tele iOS custom UI and feature modules
        |
        +-- Main header capsules
        +-- Status Bar overlay, state provider, icon renderer, configuration
        +-- Message bookmark action and Saved Messages forwarding
        +-- Jalali date conversion and date presentation
        +-- Hidden chats / hidden accounts
        +-- Glass / visual components and settings
        |
Persistence and configuration
        |
        +-- Existing Telegram/Nekogram settings and preference helpers
        +-- Feature-specific helpers and persisted switches
```

This is a conceptual map. The exact call graph, lifecycle owners, setting keys, and persistence format must be confirmed from source before modifying any feature.

## Verified source areas at snapshot commit

### Status Bar
- `org/telegram/messenger/statusbar/StatusBarConfig.java`
- `org/telegram/ui/Components/StatusBar/StatusBarController.java`
- `org/telegram/ui/Components/StatusBar/StatusBarIconRenderer.java`
- `org/telegram/ui/Components/StatusBar/StatusBarOverlayView.java`
- `org/telegram/ui/Components/StatusBar/StatusBarStateProvider.java`
- `tw/nekomimi/nekogram/settings/StatusBarStudioActivity.java`

Data flow to verify during future fixes:
Android system state -> state provider -> controller/configuration -> icon renderer/overlay -> activity/window lifecycle.

Known outstanding runtime issue reported by owner: cellular signal indicator remains visually empty. Treat as unresolved until verified on a physical device with diagnostic logs.

### Main header
- `org/telegram/messenger/mainheader/MainHeaderConfig.java`
- `org/telegram/ui/Components/HeaderStudio/MainHeaderCapsulesView.java`
- `org/telegram/ui/Components/HeaderStudio/HeaderCenterStatusView.java`
- `tw/nekomimi/nekogram/settings/MainHeaderCustomizerActivity.java`

### Message rendering and bookmark
- `org/telegram/ui/Cells/ChatMessageCell.java`
- `xyz/nextalone/nagram/helper/BookmarksHelper.kt`
- `tw/nekomimi/nekogram/ui/BookmarkManagerActivity.java`
- `tw/nekomimi/nekogram/ui/BookmarksActivity.java`

Owner-reported expected behavior: bookmark control is a separate circular action beside eligible incoming messages, forwards the message to the current account's Saved Messages, and is excluded from the Saved Messages conversation itself. Confirm current implementation and state tracking in source before changing it.

### Jalali calendar
- `tw/nekomimi/nekogram/helpers/JalaliDateHelper.kt`
- `tw/nekomimi/nekogram/shamsicalendar/PersianDate.java`
- `tw/nekomimi/nekogram/shamsicalendar/PersianDateFormat.java`

Owner-reported behavior: optional switch; chat date separators use Jalali dates when enabled; month names and numerals follow app language; weekday names remain Persian.

### Hidden chats / accounts
- `tw/nekomimi/nekogram/helpers/HiddenChatsHelper.kt`
- `tw/nekomimi/nekogram/settings/HiddenChatsSettingsActivity.kt`
- `org/telegram/ui/HiddenChatsListActivity.java`
- `org/telegram/ui/HiddenAccountsActivity.java`

Confirm all security, lock, filtering, and restoration behavior against current source and device tests; file existence alone does not prove complete behavior.

## Build and configuration
- Root project and module Gradle files define build configuration.
- `.github/workflows/` contains CI/build workflows.
- `TMessagesProj/src/main/AndroidManifest.xml` defines Android application components and permissions.
- `TMessagesProj/src/main/res/` contains localized strings and drawable resources.

## Change safety
- Prefer the smallest possible change to the responsible feature module.
- Preserve Telegram message models, server timestamps, and native forwarding APIs.
- Keep Android system state sourced from platform APIs; do not hardcode status indicators.
- Avoid introducing duplicate listeners, duplicate settings, or competing rendering paths.
- Test runtime behavior on device; compilation is not sufficient.
