# Reader V2 implementation plan

## Current committed UI milestone
- Full-screen landscape illustration canvas; image uses crop-to-fill.
- English sentences are overlaid in a centered lower subtitle panel.
- Sentences can be selected individually; Play reads the selected sentence, or the whole page when none is selected.
- Four left-side controls: Play, Record/Cancel, Score, Translate.
- Sentence translation dialog and tappable word chips with a word detail/playback dialog.
- Local microphone recording to AAC/M4A, explicit finish/cancel, replay, and automatic local file retention.
- Reading page index is restored per book.

## Required next milestones
### Recording reliability
- Add a durable recording index keyed by book/page/segment IDs.
- Restore saved recordings after process restart and allow multiple takes, rename/delete, and choose the accepted take.
- Add elapsed-time indicator and robust pause/resume/background interruption handling.
- Implement silence detection as a suggestion only; never stop during a natural reading pause without a sufficiently long configurable silence window.
- Build full-book playback from ordered sentence recordings. Export a genuinely merged audio file only after validating a media muxing pipeline; a playlist must not be mislabeled as a merged file.

### Pronunciation assessment
- Integrate a real en-US pronunciation assessment service through a backend-issued short-lived token.
- Never package permanent cloud keys in the APK.
- Return overall, fluency, completeness, and per-word feedback when supported by the provider.
- Clearly show unavailable/network states; never invent scores.
- Let the learner replay the reference and their take, then re-record only the target sentence/word.

### Learning data
- Persist attempts, accepted recordings, scores, vocabulary, and last page using stable IDs.
- Keep learning records when a book is updated and IDs remain unchanged.
- Add a vocabulary review screen and page thumbnail navigation.

## Current limitations (do not represent as completed)
- Cloud pronunciation scoring is not configured.
- Word dialog currently supports meaning and TTS playback; word-level recording and assessment are pending.
- Silence-based automatic recording stop is pending; recording currently has an explicit Finish control.
- Whole-book recording assembly/export is pending; current recordings are saved per selected sentence or page.
- A real device test is still required for microphone permission, recording, playback, and tablet layout.
