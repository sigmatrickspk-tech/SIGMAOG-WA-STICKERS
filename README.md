# SigmaOG WA Stickers

<!-- LIVE_LINKS_START -->
## Open Live Website & Download Android App

[![Open Live Website (Vercel)](https://img.shields.io/badge/Open_Live_Website-25D366?style=for-the-badge)](https://sigmaog-wa-stickers.vercel.app/) [![Download Android APK](https://img.shields.io/badge/Download_Android_APK-FFB300?style=for-the-badge)](https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/latest/download/SigmaOG-WA-Stickers.apk)

- **Open Live Website (Vercel):** [https://sigmaog-wa-stickers.vercel.app/](https://sigmaog-wa-stickers.vercel.app/)
- **Direct Android APK Download:** [https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/latest/download/SigmaOG-WA-Stickers.apk](https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/latest/download/SigmaOG-WA-Stickers.apk)
- **All APK Releases:** [https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/latest](https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/latest)
- **GitHub Pages Mirror:** [https://sigmatrickspk-tech.github.io/SIGMAOG-WA-STICKERS/](https://sigmatrickspk-tech.github.io/SIGMAOG-WA-STICKERS/)
<!-- LIVE_LINKS_END -->

Android WhatsApp sticker pack creator featuring photorealistic Desi & viral meme packs, live internet memes, real meme sound effects & custom audio, interactive animations, AI Sticker Studio with on-device edge-detection auto-cropping & background removal, custom sticker pack folders, personalized For You recommendations, an auto-sliding banner carousel, FAQ/Support desk, Google + Email/Password CAPTCHA Sign-In, and a PIN-locked Admin Panel with automatic Session Out.

## Live Website Deployment (Vercel & GitHub Pages)

The interactive companion website is located in [`docs/`](docs/index.html) and configured for zero-config deployment on **Vercel** via [`vercel.json`](vercel.json) as well as **GitHub Pages** via [`.github/workflows/deploy-website.yml`](.github/workflows/deploy-website.yml).

## Automatic Direct APK Build & Download (GitHub Releases)

[`.github/workflows/build-apk-release.yml`](.github/workflows/build-apk-release.yml) automatically builds a fresh signed `SigmaOG-WA-Stickers.apk` from source on every push to `main` or `master` and publishes it under **Releases -> Latest**. All **Download APK** buttons on the website connect directly to that release.

> **Optional Firebase Cloud Sync in CI APK:** To bake your real `app/google-services.json` into GitHub-built APKs, add a GitHub repository secret named `GOOGLE_SERVICES_JSON_BASE64` containing the base64-encoded `app/google-services.json`. Even without the secret, the CI APK builds cleanly and works immediately with Email & Password + CAPTCHA sign-in and all offline/local features.
