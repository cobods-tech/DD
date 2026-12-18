# Book Package Format — v1

A book is distributed as a ZIP file. Example layout:

```text
the-chinese-zodiac.zip
├── book.json
├── cover.webp
├── pages/
│   ├── page-001.webp
│   └── page-002.webp
├── audio/
│   ├── page-001.mp3
│   └── words/
└── fonts/                 # optional, licensed fonts only
```

## Manifest example

```json
{
  "schemaVersion": 1,
  "book": {
    "id": "the-chinese-zodiac",
    "title": "The Chinese Zodiac",
    "language": "en-US",
    "translationLanguage": "zh-CN",
    "cover": "cover.webp",
    "version": 1
  },
  "pages": [
    {
      "id": "page-001",
      "order": 1,
      "image": "pages/page-001.webp",
      "segments": [
        {
          "id": "p001-s001",
          "type": "sentence",
          "text": "Long ago, the Jade Emperor wanted to choose twelve animals.",
          "translation": "很久以前，玉皇大帝想选出十二种动物。",
          "words": [
            {"id":"p001-w001","text":"Long","translation":"很久以前"},
            {"id":"p001-w002","text":"ago","translation":"以前"},
            {"id":"p001-w003","text":"the","translation":"这位"},
            {"id":"p001-w004","text":"Jade","translation":"玉"},
            {"id":"p001-w005","text":"Emperor","translation":"皇帝"}
          ],
          "audio": "audio/page-001.mp3"
        }
      ]
    }
  ]
}
```

## Rules
- IDs are stable across revisions whenever the learning item remains the same.
- All paths are relative to the ZIP root and must remain inside the extracted package directory.
- Supported image formats for v1: WebP, PNG, JPEG.
- Supported audio formats for v1: MP3, WAV, M4A.
- Word-level timing is optional; if omitted, use sentence playback without word-follow highlighting.
- Package importer must validate schema version, IDs, path safety, file existence, and resource limits before installation.
- The sample manifest is illustrative; the full story text and translations must be authored and rights-cleared before release.
