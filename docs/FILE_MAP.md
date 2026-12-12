# Tele iOS — Source File Map

Paths below were confirmed to exist in the repository tree at snapshot commit `5d84eb578607ce05485dea0bebe2ac15c09b6b76`. Descriptions are based on names and known project context; inspect each file before relying on implementation details.

| Area | File | Responsibility / notes |
|---|---|---|
| Status Bar config | `TMessagesProj/src/main/java/org/telegram/messenger/statusbar/StatusBarConfig.java` | Status Bar configuration model |
| Status Bar controller | `TMessagesProj/src/main/java/org/telegram/ui/Components/StatusBar/StatusBarController.java` | Controller / orchestration |
| Status Bar renderer | `TMessagesProj/src/main/java/org/telegram/ui/Components/StatusBar/StatusBarIconRenderer.java` | Custom icon drawing |
| Status Bar overlay | `TMessagesProj/src/main/java/org/telegram/ui/Components/StatusBar/StatusBarOverlayView.java` | Overlay view |
| Status Bar state | `TMessagesProj/src/main/java/org/telegram/ui/Components/StatusBar/StatusBarStateProvider.java` | System state provider |
| Status Bar settings | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/settings/StatusBarStudioActivity.java` | Status Bar customization screen |
| Main header config | `TMessagesProj/src/main/java/org/telegram/messenger/mainheader/MainHeaderConfig.java` | Main header configuration |
| Main header capsules | `TMessagesProj/src/main/java/org/telegram/ui/Components/HeaderStudio/MainHeaderCapsulesView.java` | Main header capsule view |
| Header center status | `TMessagesProj/src/main/java/org/telegram/ui/Components/HeaderStudio/HeaderCenterStatusView.java` | Center status/header element |
| Header customizer | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/settings/MainHeaderCustomizerActivity.java` | Main header settings/customizer |
| Message cell | `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java` | Telegram message cell; bookmark placement/rendering integration |
| Bookmark helper | `TMessagesProj/src/main/kotlin/xyz/nextalone/nagram/helper/BookmarksHelper.kt` | Bookmark-related helper; inspect exact persistence/forwarding behavior |
| Bookmark manager | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/ui/BookmarkManagerActivity.java` | Bookmark manager UI |
| Bookmarks activity | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/ui/BookmarksActivity.java` | Bookmark screen/activity |
| Jalali helper | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/helpers/JalaliDateHelper.kt` | Jalali date helper |
| Persian date | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/shamsicalendar/PersianDate.java` | Persian calendar date representation/conversion |
| Persian date format | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/shamsicalendar/PersianDateFormat.java` | Persian date formatting |
| Hidden chats helper | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/helpers/HiddenChatsHelper.kt` | Hidden chat helper |
| Hidden chats settings | `TMessagesProj/src/main/java/tw/nekomimi/nekogram/settings/HiddenChatsSettingsActivity.kt` | Hidden chats settings |
| Hidden chats list | `TMessagesProj/src/main/java/org/telegram/ui/HiddenChatsListActivity.java` | Hidden chats UI |
| Hidden accounts | `TMessagesProj/src/main/java/org/telegram/ui/HiddenAccountsActivity.java` | Hidden accounts UI |
| Android manifest | `TMessagesProj/src/main/AndroidManifest.xml` | Components and permissions |
| Module Gradle | `TMessagesProj/build.gradle` | Android module build configuration |
| Debug build workflow | `.github/workflows/tele-ios.yml` | Tele iOS debug build workflow |

## How to use this map
1. Search for the setting key / preference name first.
2. Trace the setting UI to the configuration object.
3. Trace configuration to the view/controller that consumes it.
4. Trace callbacks and persistence separately.
5. Test the exact user-visible behavior on a physical device.
6. Update this map if classes move or responsibilities change.
