# Security Policy

## Offline & Privacy Architecture

TeXRead is designed as a strictly offline Android application:

- **No Internet Permission:** The app does not declare `android.permission.INTERNET`.
- **Hardened WebView Sandbox:** The KaTeX reader `WebView` sets `blockNetworkLoads = true`, `allowContentAccess = false`, `allowFileAccessFromFileURLs = false`, and `allowUniversalAccessFromFileURLs = false`, scoping local asset loading strictly to `file:///android_asset/katex/`.
- **HTML & URL Sanitization:** Untrusted `.tex` content is HTML-escaped prior to DOM insertion, and `\href`/`\url` targets are restricted to `http://`, `https://`, and `mailto:` schemes.

## Reporting a Vulnerability

If you discover a security issue (such as an XSS vector in `LatexReflowParser.kt`, an unsafe `WebView` bridge interaction, or a file-path traversal bug):

1. **Do not** open a public GitHub Issue with exploit details.
2. Use GitHub's **Private Vulnerability Reporting** under the repository's **Security** tab (or contact the maintainer directly).
3. Include a minimal `.tex` reproducer or steps to reproduce and the affected app version.

We aim to acknowledge reports promptly and publish patched APK releases via GitHub Releases with verified `SHA256SUMS.txt`.
