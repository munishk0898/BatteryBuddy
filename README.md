# BatteryBuddy

A tiny pixel pet that lives on your Android screen and whose mood follows your battery.
It snacks while charging, runs around when the battery is full of energy, gets sleepy when it runs low,
and lies down with a "FEED ME" sign when it is nearly empty.

## Features

- Four original pixel pets, all free: **Volty**, **Mochi Cat**, **Sprout** and **Bolt Bot** (its chest light shows your battery colour).
- The pet walks along the bottom of the screen, climbs walls, crawls upside down on the top edge, falls with gravity and bounces.
- Drag it, throw it, or tap it for a jump and a heart.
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
- Optional battery badge with five styles (classic face, face fill, mini pet, heart, minimal dot) that can follow the pet or sit in a corner.
- Up to three pets, four sizes, speed, opacity and frame rate settings.
- Ghost mode, so touches pass straight through the pet.
- Hide in landscape, start on boot, Quick Settings tile, and a "Recall pet" button.
- Themes: System, Sunny Charge, Mint Pixel and Night Arcade, plus wallpaper colours on Android 12 and newer.

## Privacy

**No internet permission. No data collected or shared. Everything stays on your phone.**

The app has no network access at all, no analytics, no ads and no accounts. Settings are stored on the device only and are excluded from backups.

## Install

1. Open the GitHub Release named **latest** in this repository.
2. Download `BatteryBuddy.apk` on your phone.
3. Open the file and allow installing from your browser or file manager when Android asks.
4. Open BatteryBuddy and follow the short setup.

Requires Android 8.0 or newer.

## Permissions

| Permission | Why |
| --- | --- |
| Display over other apps | Lets the pet appear on top of other apps. |
| Foreground service (special use) | Keeps the pet running while it is on screen. |
| Notifications (Android 13 and newer, optional) | Shows the quiet "pet is out" notification with a Hide button. |
| Run at startup | Only used if you turn on "Start on boot". |

There is no Accessibility service and no network permission.

## Battery use

The pet animates at 8 to 12 frames per second only while the screen is on, and stops completely when the screen turns off.
Battery changes come from the system broadcast, so the app never polls.
