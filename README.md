# Quran ul Kareem

A native Android Quran companion built with Kotlin and Jetpack Compose.

## Current foundation
- Premium midnight-teal and warm-gold visual system.
- Home dashboard and bottom navigation for Quran, Tafseer, Reward Count, and More.
- Reader-ready project structure and accessible Compose components.
- Reward Count foundation distinguishes Arabic Quran reading from translation reading.
- GitHub Actions Android debug build workflow.

## Planned content and features
- Complete 114-surah / 30-juz Quran reader with offline Arabic text.
- Urdu translations and tafseer from the specified Deobandi works, subject to verified source files and redistribution permissions.
- Classical Arabic tafseer integrations.
- Search, bookmarks, notes, reading history, audio recitation, revision tools, and daily goals.
- Daily, weekly, and lifetime reading statistics.

**Reward Count note:** letter counts and reward estimates are informational estimates, not a guaranteed tally of divine reward. Translation reading is tracked separately from Quranic Arabic reading.

## Build
Open the project in Android Studio (JDK 17, Android SDK 35), or run:

```bash
gradle assembleDebug
```

The CI workflow builds a debug APK on pushes and pull requests. A signed release workflow will be added after release-signing credentials are configured securely in GitHub Actions secrets.

## Content integrity
Quranic text, translations, tafseer, and audio must be sourced from verified providers with clear attribution and compatible redistribution terms. This repository does not bundle unverified or copyrighted source texts.
