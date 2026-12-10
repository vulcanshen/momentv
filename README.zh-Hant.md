<img src="docs/icon.png" width="96" alt="">

# MomenTV

[English](README.md) | 繁體中文

給 Android TV 用的桌面時鐘：全螢幕顯示時間、日期、月曆、目前天氣和一週預報，背景可以是每十分鐘隨機換一張的照片，也可以是帶有現場聲音、循環播放的自然影片，還能配上輕柔的鋼琴音樂。

![背景是隨機照片的 MomenTV](docs/screenshot.zh-Hant.png)

同一個畫面換成場景，背景是 Yellowstone 的 Lower Falls 循環影片：

![背景是影片場景的 MomenTV](docs/scene.zh-Hant.jpg)

## 安裝

MomenTV 沒有上架 Google Play，要自己把 APK 送到電視上安裝。

1. 到 [Releases](../../releases) 下載最新的 `MomenTV-x.y.z.apk`。
2. 把檔案送到電視。可以在電視和手機（或電腦）都裝 [LocalSend](https://localsend.org) 來傳，也可以用 USB 隨身碟。
3. 在電視上點開 APK。第一次安裝時，電視會要求你允許這個來源「安裝不明的應用程式」，照畫面指示開啟後再點一次。
4. 安裝完成後，MomenTV 會出現在電視的應用程式列表裡。

需要 Android TV 8.0 以上。

## 使用

- 打開就是全螢幕畫面，會讓螢幕保持開啟。
- 第一次開啟時，會依網路位置猜測你所在的城市來顯示天氣。
- 按遙控器的 **OK 鍵**會打開設定，可以換天氣的城市、背景、聲音和介面語言；「關於」裡看得到目前安裝的版本，還有一個連到這個頁面的 QR code。
- 背景預設是隨機照片，也可以改選場景。場景是有聲音的循環影片，選的時候會下載並存在電視裡，換成別的背景後就會刪掉。想小聲一點，用電視的音量鍵調整。
- 在「**聲音**」裡可以把場景的環境音換成鋼琴音樂，或是關掉聲音。背景是照片時也能播音樂；音樂在選用時下載，改選別的就會刪掉。電視上只會留著正在用的場景和音樂，最多約 50 MB。
- 換城市時，輸入城市名稱後按鍵盤上的搜尋，再從結果裡選一個。
- 介面語言預設跟著電視的系統語言，也可以自己指定。目前有英文、繁體中文、日文、韓文和西班牙文。

## 用到的網路服務

MomenTV 不需要帳號，也不蒐集任何資料，但會連到下列服務：

| 服務 | 用途 |
|---|---|
| [Open-Meteo](https://open-meteo.com) | 天氣資料、搜尋城市 |
| [Lorem Picsum](https://picsum.photos) | 隨機背景照片 |
| [GitHub](https://github.com/vulcanshen/momentv/releases/tag/media) | 選某個場景或選用音樂時，下載對應的檔案 |
| [ipwho.is](https://ipwho.is) | 依 IP 位址猜測所在城市（只在還沒選城市，或你選了「自動偵測我的所在地」時） |

## 場景

| 場景 | 來源 |
|---|---|
| Lower Falls · Yellowstone | [影片](https://www.nps.gov/yell/learn/photosmultimedia/vl_lowerfalls.htm)，使用影片原音 |
| Castle Geyser · Yellowstone | [影片](https://www.nps.gov/yell/learn/photosmultimedia/vl_castlegeyser.htm)，使用影片原音 |
| Grand Prismatic Spring · Yellowstone | [影片](https://www.nps.gov/yell/learn/photosmultimedia/vl_grandprismatic.htm)，聲音取自[環境錄音](https://www.nps.gov/yell/learn/photosmultimedia/sounds-soundscapes.htm) |
| Firehole River · Yellowstone | [影片](https://www.nps.gov/yell/learn/photosmultimedia/vl_fireholewinter.htm)，聲音取自[環境錄音](https://www.nps.gov/yell/learn/photosmultimedia/sounds-soundscapes.htm) |
| Gallatin Range · Yellowstone | [影片](https://www.nps.gov/yell/learn/photosmultimedia/vl_gallatinswinter.htm)，聲音取自[環境錄音](https://www.nps.gov/yell/learn/photosmultimedia/sounds-soundscapes.htm) |

素材全部來自 Yellowstone National Park 的影片庫與聲音庫，屬公有領域，由 National Park Service 提供。影片用 `tools/make-loop.sh` 剪成頭尾相接的循環，沒有聲音的片段再用 `tools/add-sound.sh` 配上環境錄音（兩者都需要 ffmpeg），成品放在 [`media` Release](../../releases/tag/media) 裡。

## 音樂

音樂是 [Open Goldberg Variations](https://www.opengoldbergvariations.org/) 裡的四首慢板：J.S. Bach 的 Goldberg Variations（BWV 988），由 Kimiko Ishizaka 演奏，以 CC0 釋出。檔案原封不動取自 [Wikimedia Commons](https://commons.wikimedia.org/wiki/Category:Open_Goldberg_Variations)。

## 自己建置

需要 JDK 17 以上和 Android SDK（platform 36）。

```sh
./gradlew assembleDebug
```

APK 會在 `app/build/outputs/apk/debug/`。

## 發布

推一個 `v` 開頭的 tag（例如 `v0.3.0`），GitHub Actions 就會建置簽章過的 APK 並建立 Release。簽章金鑰由 repo 的 secrets 提供：`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`。

## 授權

以 [GPL-3.0](LICENSE) 授權釋出。
