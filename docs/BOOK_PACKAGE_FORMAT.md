# Book Package Format — v1

The app is a reusable reader. Each title is delivered as a ZIP asset package; importing a new ZIP does not require rebuilding the APK.

## Package layout

```text
book.zip
├── book.json
├── cover.webp
├── pages/
│   ├── page-001.webp
│   └── page-002.webp
└── audio/                 # optional prerecorded narration
    ├── page-001.mp3
    └── words/
```

## Manifest

```json
{
  "schemaVersion": 1,
  "book": {
    "id": "example-book",
    "title": "Example Book",
    "language": "en-US",
    "translationLanguage": "zh-CN",
    "cover": "cover.webp",
    "version": 1
  },
  "pages": [
    {
      "id": "page-001",
      "order": 1,
      "title": "A New Day",
      "image": "pages/page-001.webp",
      "segments": [
        {
          "id": "p001-s001",
          "type": "sentence",
          "text": "The little fox woke up.",
          "translation": "小狐狸醒来了。",
          "words": [
            {"id":"p001-w001","text":"The","translation":"这只"},
            {"id":"p001-w002","text":"little","translation":"小小的"},
            {"id":"p001-w003","text":"fox","translation":"狐狸"},
            {"id":"p001-w004","text":"woke","translation":"醒来"},
            {"id":"p001-w005","text":"up.","translation":""}
          ],
          "audio": "audio/page-001.mp3"
        }
      ]
    }
  ]
}
```

## Validation and compatibility

- IDs must be unique within a book and stable between revisions.
- All resource paths are relative to the ZIP root. Absolute paths and parent-directory traversal are rejected.
- v1 images: WebP, PNG, JPEG. Audio: MP3, WAV, M4A.
- Maximum 300 pages, 600 ZIP entries, 24 MiB per extracted entry and 120 MiB total extracted content in the first importer.
- Every referenced page image must exist. Audio is optional.
- Word timing is optional. When omitted, sentence-level narration remains available.
- Import is staged before installation; malformed packages are rejected.
- New books are content-only packages and must not require a new APK.

## Speech provider contract

The reader UI calls a provider abstraction rather than depending on a specific cloud vendor. The production provider will support US English neural TTS, word-boundary timing, pronunciation assessment and short-lived authorization. Permanent cloud API secrets must never be embedded in the APK or committed to this repository.

The first UI build uses Android's system TextToSpeech as a functional local fallback. Cloud speech and pronunciation scoring are separate follow-up integrations.

## Source and rights

The story wording and page sequence must be extracted from the supplied source video. Illustrations are to be newly created artwork, not copied frames or traced copyrighted illustrations. The sample wording above is schema-only placeholder text and is not part of the first title.
