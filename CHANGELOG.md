# Changelog

All notable changes to **TeXRead** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-12-09

### Improved
- **Recolored Equation Highlighting:** Dedicated WCAG-calibrated equation ink and subtle highlight tints across all 5 eye-care themes for inline and display formulas, while standalone symbols (`→`, `⇒`, `★`, `•`) stay unboxed.
- **Cognitive Reading Ergonomics:** Optimal 64-character reading width, calmer inter-section whitespace, structured study/PYQ/example blocks (`[21-Q25]`, `Example 1:`), and high-legibility answer badges (`Ans: (C)`).
- **Simplified Vault & Distraction-Free Reader:** Clean Vault list focusing on title, folder, and progress with a collapsible top-bar search, streamlined Reading Comfort sheet and dialogs, and auto-hiding minimal top/bottom `Aa` reader bars on scroll.

## [1.0.0] - 2026-12-09

### Added
- **100% Offline KaTeX Rendering Engine:** Bundled KaTeX 0.16.11 CSS, JS, `auto-render.min.js`, and 20 WOFF2 fonts under `app/src/main/assets/katex/` with network loading disabled in `WebView`.
- **Mobile-First LaTeX Reflow Parser (`LatexReflowParser`):**
  - Strips multi-column desktop print macros (`multicols*`, `geometry`, `\scriptsize`, `\linespread`, `\titlespacing`, `\titleformat`, `\pagestyle`).
  - Extracts `\definecolor` declarations (RGB, rgb, HTML, gray) with automatic WCAG 2.1 contrast adaptation (`WcagColorAdapter`) across light, sepia, sage, charcoal dark, and AMOLED themes.
  - Reflows `\colorbox{\parbox{...}}` banners, hierarchical headings with TOC anchors, horizontally scrollable `tabular`/`tabularx`/`booktabs` tables, nested `itemize`/`enumerate` lists, inline formatting macros, and overflow-protected math blocks.
- **5 Eye-Care Reading Themes & Live Typography Sheet:** Paper Daylight, Warm Sepia, Sage Eye-Rest, Charcoal Night, and AMOLED Midnight with live CSS variable injection (font size `13–24sp`, leading `1.30–1.85x`, spacing presets, bundled Noto Sans / Noto Serif / JetBrains Mono typefaces, and `12/18/26dp` margins) persisted via Jetpack DataStore.
- **Offline Study Vault (Room + Internal Storage):**
  - Preloaded Mechanical Engineering LaTeX study sheet (`starter_dynamics.tex`).
  - SAF `.tex`/`.ltx`/`.txt` import, Quick Paste Studio with live section/equation counters, in-app `.tex` source editor, folder/favorites filtering, full-text search, reading progress bars, and `FileProvider` `.tex` export/share.
- **Seamless Reader Navigation:** Auto-hiding reading chrome, interactive Outline/TOC drawer with live section highlighting, in-document search with Next/Previous match jumping, and exact scroll position persistence.
- **GitHub Actions CI & Release Pipeline:** Automated unit test execution, Debug/Release APK builds, SHA-256 checksums, and GitHub Release publishing on version tags (`v*`).
