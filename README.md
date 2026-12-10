<img src="docs/icon.png" width="96" alt="">

# MomenTV

English | [繁體中文](README.zh-Hant.md)

An ambient clock for Android TV. It fills the screen with the time, the date, a month calendar, the current weather and a seven-day forecast, over a random photo that changes every ten minutes, or over a looping nature video with its own sound. It can play quiet piano music too.

![MomenTV over a random photo](docs/screenshot.en.png)

The same screen over a scene, a looping video of Lower Falls in Yellowstone:

![MomenTV over a video scene](docs/scene.en.jpg)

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
- Press **OK** on the remote to open the settings, where you can change the weather city, the background, the sound and the language. **About** shows the version you have installed and a QR code that leads to this page.
- The background is random photos unless you pick a scene. A scene is a looping video with sound; it is downloaded when you pick it and kept on the TV until you pick another background. Use the TV volume to turn the sound down.
- Under **Sound** you can swap the sound of the scene for piano music, or turn sound off. The music also plays over the photos; it is downloaded when you choose it and removed when you switch away. Only the scene and the music in use take up space on the TV, about 50 MB at most.
- To change the city, type a name, press search on the keyboard, then pick one of the results.
- The interface follows the TV system language unless you pick one yourself. English, Traditional Chinese, Japanese, Korean and Spanish are available.

## Network services

MomenTV needs no account and collects no data, but it does connect to these services:

| Service | Used for |
|---|---|
| [Open-Meteo](https://open-meteo.com) | Weather data and city search |
| [Lorem Picsum](https://picsum.photos) | Random background photos |
| [GitHub](https://github.com/vulcanshen/momentv/releases/tag/media) | Downloading a scene video, or the music, when you pick it |
| [ipwho.is](https://ipwho.is) | Guessing your city from your IP address (only before you have picked a city, or when you choose "Detect my location automatically") |

## Scenes

| Scene | Source |
|---|---|
| Lower Falls · Yellowstone | [Video](https://www.nps.gov/yell/learn/photosmultimedia/vl_lowerfalls.htm) with its own sound |
| Castle Geyser · Yellowstone | [Video](https://www.nps.gov/yell/learn/photosmultimedia/vl_castlegeyser.htm) with its own sound |
| Grand Prismatic Spring · Yellowstone | [Video](https://www.nps.gov/yell/learn/photosmultimedia/vl_grandprismatic.htm), sound from the [soundscapes](https://www.nps.gov/yell/learn/photosmultimedia/sounds-soundscapes.htm) |
| Firehole River · Yellowstone | [Video](https://www.nps.gov/yell/learn/photosmultimedia/vl_fireholewinter.htm), sound from the [soundscapes](https://www.nps.gov/yell/learn/photosmultimedia/sounds-soundscapes.htm) |
| Gallatin Range · Yellowstone | [Video](https://www.nps.gov/yell/learn/photosmultimedia/vl_gallatinswinter.htm), sound from the [soundscapes](https://www.nps.gov/yell/learn/photosmultimedia/sounds-soundscapes.htm) |

All of it comes from the Yellowstone National Park video and sound libraries, is in the public domain, and is used courtesy of the National Park Service. The clips are edited into seamless loops with `tools/make-loop.sh`, silent ones are given an ambient recording with `tools/add-sound.sh` (both need ffmpeg), and the results are published as files of the [`media` release](../../releases/tag/media).

## Music

The music is four slow pieces from the [Open Goldberg Variations](https://www.opengoldbergvariations.org/): J.S. Bach's Goldberg Variations, BWV 988, played by Kimiko Ishizaka and released under CC0. The files are unchanged copies of the ones on [Wikimedia Commons](https://commons.wikimedia.org/wiki/Category:Open_Goldberg_Variations).

## Build

You need JDK 17 or later and the Android SDK (platform 36).

```sh
./gradlew assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/`.

## Release

Push a tag that starts with `v`, such as `v0.3.0`, and GitHub Actions builds a signed APK and creates the release. The signing key comes from the repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

## License

Released under the [GPL-3.0](LICENSE).
