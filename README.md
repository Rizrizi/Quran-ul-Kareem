# Quran ul Kareem

A native Android Quran companion built with Kotlin and Jetpack Compose.

## Included in this build
- Midnight-teal / warm-gold Compose interface.
- Surah index with all 114 chapters, searchable by name or number.
- Uthmani Arabic chapter reader and 30-Juz navigation through Quran.com API v4.
- Quran text search.
- On-device chapter cache for chapters already opened; cached chapters can be reopened offline.
- Per-Ayah bookmarks and personal notes, stored locally.
- Recitation playback integration using the chapter recitation endpoint (default reciter ID 7 / Mishary Alafasy).
- Translation and tafseer resource catalogue selection; selected resource text is requested with the verse list when available.
- Reward Count: today and lifetime Arabic word/letter totals, unique Ayah counts, seven-day totals, current reading streak, and editable daily Ayah goal.
- Translation text is kept separate from Arabic reading counters.
- A single GitHub Actions workflow builds an installable debug APK.

## Requested scholarly content
The app exposes source selection for:
- Urdu: Sheikh-ul-Hind / Maulana Mahmood Hasan, Tafsir Usmani / Maulana Shabbir Ahmad Usmani, and Bayan ul Quran / Maulana Ashraf Ali Thanwi.
- Arabic: Ibn Kathir, al-Tabari, al-Qurtubi, al-Baghawi, and al-Sa'di.

The source selector only enables an edition if it is actually listed by the connected content catalogue. It does not substitute a different scholar or fabricate text. If an exact edition is not in the provider catalogue, a verified licensed content package and permission are still required before it can be included. Public catalogue availability and redistribution rights are not assumed to be the same thing.

## Current limitations
- Offline availability is per chapter after it has been opened online; there is no preloaded full-Quran offline database yet.
- Audio is streamed; background playback service, downloaded audio library, multiple-reciter picker and lock-screen controls are not included yet.
- Notes and bookmarks are local to this device; cloud backup/export is not included.
- Hifz/revision mode, prayer tools, widgets, and signed Play Store release are not included.
- Seven-day totals and current streak are local-device estimates based on dates when Ayahs were marked read.

## Reward Count integrity
Letter counts are calculated from Arabic-script letters after excluding combining marks. An Ayah contributes once per day to daily totals and once ever to lifetime unique-Ayah totals. The reward number is an informational estimate, not a guaranteed tally of divine reward. Actual reward is with Allah.

## Build
Requires JDK 17 and Android SDK 35. Run `gradle assembleDebug` or use the repository's one GitHub Actions workflow.

A release-signing key must be generated and stored securely as GitHub Actions secrets before a signed release APK can be produced. No private signing key is committed to this repository.
