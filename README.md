# Kids English Reader

A reusable Android picture-book reading and pronunciation practice engine.

## Product principles
- Engine and book content are separate. New books are imported as ZIP packages; no app rebuild is required for new content.
- Landscape-first UI with phone and tablet responsive layouts.
- Tap page, sentence, or word to play American English speech; tap a word to view its translation.
- Recording and playback are local features. Cloud pronunciation assessment is an independent service.
- Learning history is keyed by book/page/content IDs and survives book-package updates.

## First release
1. Android app foundation and landscape reading workspace.
2. ZIP + JSON book package validation/import.
3. Original illustrated first title: *The Chinese Zodiac*.
4. TTS provider abstraction, initially Azure Speech.
5. Pronunciation assessment provider abstraction, initially Azure Speech.
6. Recording, playback, progress, and assessment history.

## Repository layout
- `app/`: Android application.
- `docs/`: product and package specifications.
- `sample-books/`: sample book manifests and authoring examples.
- `tools/`: package validation utilities.

## Build
Open the repository in Android Studio with a current stable Android Gradle Plugin / JDK 17 setup, or run:

```bash
./gradlew assembleDebug
```

Azure credentials must be supplied locally or through CI secrets. Never commit API keys or speech service credentials.

## Azure 语音配置

朗读（TTS）和发音评估（Pronunciation Assessment）都走 Azure Speech，配置保存在本机设备上，不写入 APK、不提交 Git。两种填写方式：

- **应用内填写（随时可改）**：阅读页左侧「⚙ 设置」里填写密钥、区域、终结点、音色 ID、语速，保存后本机生效。
- **构建默认值**：在被 `.gitignore` 忽略的 `local.properties` 里写默认值，首次启动作为初始配置：

```properties
AZURE_SPEECH_KEY=你的密钥
AZURE_SPEECH_REGION=southeastasia
AZURE_SPEECH_ENDPOINT=https://你的终结点.cognitiveservices.azure.com/
AZURE_VOICE_NAME=en-US-JennyNeural
AZURE_SPEECH_RATE=1.0
```

- 未配置或云端失败时，朗读回退到本机系统 TTS；评测不可用时不生成虚假分数。
- 生产环境应通过后端签发临时令牌，不在客户端持有永久密钥。


## Android package
- App display name: 小兜宝学英语
- Package ID: `com.cobods.kidsenglishreader` (kept stable for overwrite updates)
- Version: 1.1.0 (versionCode 2)
- CI artifact: `xiaoduobao-xueyingyu-apk`, containing `小兜宝学英语.apk`
