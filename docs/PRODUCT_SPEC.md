# Product Specification — V1.0

## 1. Product definition
Kids English Reader is a reusable, landscape-first English picture-book learning app. The Android engine is independent from book content. A new book is delivered as an importable package; adding a book must not require a code change or APK rebuild.

## 2. First-release user experience
- Landscape phone and tablet layouts; adapt spacing and typography to available width.
- Book shelf with imported titles, cover, reading progress, and package status.
- Page reader with illustration and selectable text.
- Tap a page or sentence to hear it; tap a word to hear only that word and show its Chinese meaning.
- Highlight the active word while audio plays when timing metadata is available.
- Normal and slow playback.
- Record a full reading or selected passage; replay the recording.
- Run pronunciation assessment on a selected word, sentence, or passage.
- Show assessment feedback and mark words/segments that need another attempt.
- Persist page progress, attempts, scores, and recordings across app restarts and book content updates.

## 3. Architecture boundaries
### Android client
- Presentation: Compose UI, landscape-first adaptive layouts.
- Content: package importer, manifest validator, asset repository, page/text index.
- Speech: TTS provider interface and pronunciation assessment provider interface.
- Audio: recording, playback, caching, word-boundary synchronization.
- Learning data: local persistence with stable book/page/segment IDs.

### Cloud speech
Azure Speech is the initial provider for American English TTS and pronunciation assessment. TTS and assessment are separate interfaces even when backed by the same vendor. Credentials must not be embedded in the APK or committed to Git. Production credentials should be brokered by a small backend or short-lived token service; do not ship a permanent subscription key in the client.

## 4. Content package principles
- ZIP archive with a versioned JSON manifest and media assets.
- Stable IDs for book, page, paragraph, sentence, and word.
- Each text segment stores English text and optional Chinese translation.
- Word entries can store gloss, phonetic hint, and audio asset.
- Coordinates or text ranges connect selectable text to its page.
- Audio and image files are referenced by relative paths inside the package.
- Package validation rejects path traversal, missing assets, duplicate IDs, unsupported schema versions, and oversized files.
- Updating a book preserves learning records for unchanged stable IDs.

## 5. First title
The first sample title is *The Chinese Zodiac*. Illustrations must be newly created, high-resolution, colorful, and lively. Use the video as a reference for story beats and page sequencing only; do not reproduce copyrighted page art or scan pages verbatim.

## 6. Privacy and child-friendly design
- Ask for microphone permission only when recording or assessment is started.
- Explain when audio is sent to a cloud assessment service.
- Keep recordings local by default and provide clear deletion controls.
- Avoid public profiles, leaderboards, social sharing, ads, and unnecessary personal data.
- Provide positive, actionable feedback; do not shame learners for mistakes.

## 7. Release milestones
1. Project foundation and reader UI shell.
2. Package format, importer, and sample book.
3. TTS playback and text synchronization.
4. Recording and playback.
5. Pronunciation assessment integration and feedback UI.
6. Device testing on phone/tablet and release APK.
