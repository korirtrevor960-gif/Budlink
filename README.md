# BudLink

A simple Android home screen for your Bluetooth earbuds and headsets.

## Features (0.3.0)
- Paired audio devices with live connection status, custom names and a favourite
- **Pair new devices inside the app** (scan, tap, pair)
- **Battery level** when the earbuds report it (many cheap ones do not)
- **Equalizer**: 10 bands, presets, saved separately for each pair of earbuds
- **Auto turn on Bluetooth** when you open the app
- **One-tap connect and disconnect** with [Shizuku](https://shizuku.rikka.app/) (optional; without it BudLink opens Android's Bluetooth settings)
- **Home screen widget**: connected earbuds, battery meter, connect/disconnect and EQ on/off buttons
- Warm hand-made look with light and dark mode, a headphone-and-waveform icon and a four-segment battery meter
- About page: BudLink is created by Trevor Kipruto

## Notes
- The equalizer affects all sound on the phone and some apps block it. It keeps a small notification while on.
- Shizuku must be started again after each phone restart.
- Requires Android 8.0 or newer (the equalizer needs Android 9+).

## Get the APK
Open the **Actions** tab, pick the latest successful **Build APK** run and download **BudLink-debug**. Unzip it and install the APK.

## Credits and licence
Created by Trevor Kipruto.

BudLink is free software under the GPL-3.0 (see `LICENSE`).
- Equalizer engine from [Equalizer314](https://github.com/bearinmindcat/Equalizer314) by bearinmind (GPL-3.0), copied into `app/src/main/java/com/budlink/app/eq/`.
- The way BudLink reaches Bluetooth through Shizuku is adapted from [Bluetooth Bouncer](https://github.com/harvzor/android-bluetooth-bouncer) by harvzor (GPL-3.0).
