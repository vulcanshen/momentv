# MomenTV

English | [繁體中文](README.zh-Hant.md)

An ambient clock for Android TV. It fills the screen with the time, the date, a month calendar, the current weather and a seven-day forecast, over a random photo that changes every ten minutes.

![MomenTV on a TV](docs/screenshot.en.png)

## Install

MomenTV is not on Google Play, so you copy the APK to your TV and install it yourself.

1. Download the latest `MomenTV-x.y.z.apk` from [Releases](../../releases).
2. Get the file onto your TV. [LocalSend](https://localsend.org) works well if you install it on both the TV and your phone or computer; a USB drive works too.
3. Open the APK on the TV. The first time, the TV asks you to allow installing unknown apps from that source. Turn it on as prompted, then open the APK again.
4. MomenTV now shows up in the app list on your TV.

Requires Android TV 8.0 or later.

## Use

- Open the app and it goes full screen and keeps the display on.
- On first launch it guesses your city from your network location to show the weather.
- Press **OK** on the remote to open the settings, where you can change the weather city and the language.
- To change the city, type a name, press search on the keyboard, then pick one of the results.
- The interface follows the TV system language unless you pick one yourself. English, Traditional Chinese, Japanese, Korean and Spanish are available.

## Network services

MomenTV needs no account and collects no data, but it does connect to these services:

| Service | Used for |
|---|---|
| [Open-Meteo](https://open-meteo.com) | Weather data and city search |
| [Lorem Picsum](https://picsum.photos) | Random background photos |
| [ipwho.is](https://ipwho.is) | Guessing your city from your IP address (only before you have picked a city, or when you choose "Detect my location automatically") |

## Build

You need JDK 17 or later and the Android SDK (platform 36).

```sh
./gradlew assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/`.

## Release

Push a tag that starts with `v`, such as `v0.1.0`, and GitHub Actions builds a signed APK and creates the release. The signing key comes from the repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

## License

Released under the [GPL-3.0](LICENSE).
