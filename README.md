# BatteryBuddy

A tiny pixel pet that lives on your Android screen and whose mood follows your battery.
It snacks while charging, runs around when the battery is full of energy, gets sleepy when it runs low,
and lies down with a "FEED ME" sign when it is nearly empty.

## Features

- Four original pixel pets, all free: **Volty**, **Mochi Cat**, **Sprout** and **Bolt Bot** (its chest light shows your battery colour).
- The pet walks along the bottom of the screen, climbs walls, crawls upside down on the top edge, falls with gravity and bounces.
- Drag it, throw it, or tap it for a jump and a heart.
- Double tap tucks the pet against the nearest side edge, where it sits still for 10 minutes.
- "Snooze 15 min" in the notification hides the pets for 15 minutes, then they come back on their own.
- Moods follow the battery:
  - Charging: eats a snack, with a lightning bolt
  - 100%: celebrates
  - Above 80%: playful, runs
  - 50% to 80%: walks around
  - 20% to 50%: slower, sits more
  - 10% to 20%: sleepy, yawns and naps
  - Below 10%: lies down with a "FEED ME" sign
  - Phone above 45 °C: sweat drops
  - Battery saver on: wears a nightcap
- Optional battery badge with five styles (classic face, face fill, mini pet, heart, minimal dot). See [Battery badge](#battery-badge).
- Up to three pets, four sizes, speed, opacity and frame rate settings.
- Ghost mode, so touches pass straight through the pet.
- **Quick Settings tile** to show or hide the pet with one tap. On Android 13 and newer the app can add it for you; on older versions, edit your Quick Settings and drag the BatteryBuddy tile in.
- Hide in landscape and start on boot (both on by default), and a "Bring pet back on screen" button.
- Themes: System, Sunny Charge, Mint Pixel and Night Arcade, plus wallpaper colours on Android 12 and newer.

## Battery badge

Turn it on in the **Badge** tab. By default it sits **in the status bar, next to your battery icon**.

- Android doesn't let apps replace the real battery icon, so the badge sits beside it.
  Use **Distance from right edge** to line it up with your battery icon and percentage, and **Size** to match the status bar.
- It hides by itself when an app goes fullscreen (videos, games), and in landscape if "Hide in landscape" is on.
- It never takes touches, so pulling down the notification shade works as normal.
- Other positions are still available: follow the first pet, or any screen corner.
- Colours: green above 50%, yellow from 20% to 50%, red below 20%.

## Privacy

**No internet permission. No data collected or shared. Everything stays on your phone.**

The app has no network access at all, no analytics, no ads and no accounts. Settings are stored on the device only and are excluded from backups.

## Install

Direct download (on your phone):
https://github.com/munishk0898/BatteryBuddy/releases/download/latest/BatteryBuddy.apk

Release page: https://github.com/munishk0898/BatteryBuddy/releases/tag/latest

1. Open the download link above on your phone and download `BatteryBuddy.apk`.
2. Open the downloaded file. If Android asks, allow your browser or file manager to install unknown apps
   (on OnePlus: **Settings > Apps > Special app access > Install unknown apps**, pick your browser or Files app, turn on **Allow from this source**).
3. If Google Play Protect shows a warning about an unknown app, tap **More details**, then **Install anyway**.
   The app has no internet permission, so it cannot send anything anywhere.
4. Open BatteryBuddy and follow the short setup. Allow **Display over other apps** when asked.

Requires Android 8.0 or newer.

## Update

Download the latest APK from the same link and install it over the old version. Your pet, settings and badge choices are kept.

## Turn off and uninstall

- **Turn off for now:** tap **Turn off** in the BatteryBuddy notification, use the Quick Settings tile, or switch it off on the Home screen of the app.
- **Hide for a while:** tap **Snooze 15 min** in the notification.
- **Uninstall:** long press the BatteryBuddy icon, choose **App info**, then **Uninstall**. Nothing is left behind, because everything was stored only on your phone.

## Permissions

| Permission | Why |
| --- | --- |
| Display over other apps | Lets the pet appear on top of other apps. |
| Foreground service (special use) | Keeps the pet running while it is on screen. |
| Notifications (Android 13 and newer, optional) | Shows the quiet "pet is out" notification with Snooze and Turn off buttons. |
| Run at startup | Only used if you turn on "Start on boot". |

There is no Accessibility service and no network permission.

## Battery use

The pet animates at 8 to 12 frames per second only while the screen is on, and stops completely when the screen turns off.
Battery changes come from the system broadcast, so the app never polls.
