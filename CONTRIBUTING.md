# Contributing to TeXRead

Thank you for your interest in improving **TeXRead**! Contributions—especially new LaTeX macro/environment reflow rules, accessibility improvements, and parser test cases—are very welcome.

## Development Setup

1. Ensure you have **JDK 21 (Temurin)** and Android SDK **API 36.1** (`platforms;android-36.1`) with **Build Tools 36.0.0** installed.
2. Restore the local debug keystore before building:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```
3. Run the test suite to confirm everything passes:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

## Guidelines

- **Offline-First Principle:** Do not introduce runtime network calls, analytics, or external CDNs. All rendering assets (KaTeX, fonts, CSS) must remain bundled locally in `app/src/main/assets/` or `app/src/main/res/font/`.
- **LaTeX Parser Changes:** When adding support for new LaTeX environments or macros in `LatexReflowParser.kt`, add a corresponding unit test in `app/src/test/java/com/example/LatexReflowParserTest.kt`.
- **Accessibility & Eye-Care:** Ensure interactive Compose touch targets are at least `48.dp`, include meaningful `contentDescription` labels, and preserve WCAG 2.1 AA contrast across all 5 reading themes.
- **Security:** Never commit `.jks`, `.keystore`, or `.env` files. Escape untrusted text from `.tex` files before inserting into HTML and keep `WebView` network loads disabled.

## Pull Request Checklist

- [ ] `./gradlew :app:testDebugUnitTest` passes with zero failures.
- [ ] `./gradlew :app:assembleDebug` compiles cleanly.
- [ ] New LaTeX parser behaviors are covered by unit tests.
- [ ] Screenshots or sample `.tex` snippets are included for visual or parser changes.
