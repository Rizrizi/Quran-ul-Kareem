# Quran ul Kareem

A native Android Quran companion built with Kotlin and Jetpack Compose.

## Included in this build
- Premium midnight-teal and warm-gold Islamic dashboard, Arabic greeting and Bismillah reading panel, daily goal progress, and soft layered glass surfaces.
- Four primary sections: Quran, Tafseer, Reward Count, and More; bookmarks and notes remain accessible from More.
- Surah index with all 114 chapters, searchable by name or number.
- Uthmani Arabic chapter reader and 30-Juz navigation through Quran.com API v4.
- Quran text search.
- On-device chapter cache for chapters already opened; cached chapters can be reopened offline.
- Per-Ayah bookmarks and personal notes, stored locally.
- Recitation playback integration using the chapter recitation endpoint (default reciter ID 7 / Mishary Alafasy).
- Translation and tafseer resource catalogue selection; selected resource text is requested with the verse list when available.
- Reward Count: today and lifetime Arabic word/letter totals, unique Ayah counts, seven-day totals, current reading streak, and editable daily Ayah goal.
- Translation text is kept separate from Arabic reading counters.
- A single GitHub Actions workflow builds an installable debug APK and can build a release-signed APK after the four private signing secrets are added.

## Content scope and sources
This build is intentionally restricted to:
- Arabic Quran text (Uthmani script).
- Urdu Deobandi translation: Sheikh-ul-Hind Maulana Mahmood Hasan.
- Urdu Deobandi tafseer: Tafsir Usmani (Maulana Shabbir Ahmad Usmani) and Bayan-ul-Quran (Maulana Ashraf Ali Thanwi).

The app filters the Urdu resource catalogue by the named scholars and does not expose English translations, unrelated Urdu translations, or Arabic tafseer collections. A catalogue match is not proof of redistribution permission.

The app now includes direct online reading links for:
- Sheikh-ul-Hind's Urdu translation together with Tafsir-e-Usmani, from Noor-e-Hidayat.
- Bayan-ul-Quran by Maulana Ashraf Ali Thanvi, including the full-book and volume links listed by Online Mufti / Archive.org.

These are opened as external source editions. They are not yet imported into the verse-by-verse reader or bundled for offline use. The available Bayan-ul-Quran files are large scanned PDFs, not verified ayah-aligned text. The Noor-e-Hidayat SQL/Excel downloads could not be fetched into this build environment, so no OCR or guessed alignment is included. The app will not display a different scholar's text as a substitute.

Reference sources:
- [Tanzil Quran text and download](https://tanzil.net/download) — Uthmani Arabic text. Tanzil's terms require verbatim use, attribution, and a link to Tanzil; text must not be modified. [License](https://tanzil.net/docs/Text_License).
- [Noor-e-Hidayat](https://www.noorehidayat.org/) — publishes Arabic Quran, Urdu translation by Maulana Mahmood-ul-Hassan, and Tafseer-e-Usmani resources; its page states that materials may be used freely and requests acknowledgement/link-back. It lists downloadable SQL and Excel databases, including Tafseer-e-Usmani.
- [Quran Rihla — Mahmood al-Hasan translation](https://www.quranrihla.com/urdu/mahmud-al-hasan) — online reference for Sheikh-ul-Hind's Urdu translation.
- [Jamia Usmania — Tafseer-e-Usmani](https://jamiausmania.wordpress.com/2014/07/01/tafseer-e-usmani-urdu-by-shaykh-shabbir-ahmad-usmani-r-a/) — lists three Urdu volumes.
- [Online Mufti — Bayan-ul-Quran](https://onlinemufti.org/tafseer-books/) and [Archive.org listing](https://archive.org/details/TafseerEBayanUlQuran) — reference copies attributed to Maulana Ashraf Ali Thanwi.

**Important:** The downloadable Excel/SQL/PDF files are not yet bundled in this APK. Attempts to retrieve the spreadsheet/SQL endpoints were not successful in this build session, and third-party catalogue listings alone do not establish redistribution rights. Until a verified text package is integrated, the app will show only exact matching Deobandi resources that the connected Quran content API actually provides; it will not invent or silently substitute content.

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

A dedicated release keystore has been generated outside this repository. Add `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` as repository Actions secrets to enable automatic signed release APKs. Never commit the keystore or passwords. Keep a secure offline backup of the keystore: future updates must use the same signing identity.
