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


## Android package
- App display name: 小兜宝学英语
- Package ID: `com.cobods.kidsenglishreader` (kept stable for overwrite updates)
- Version: 1.1.0 (versionCode 2)
- CI artifact: `xiaoduobao-xueyingyu-apk`, containing `小兜宝学英语.apk`
