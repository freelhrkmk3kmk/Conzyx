<div align="center">

<img src="docs/conzyx-cover.png" alt="Conzyx" width="100%"/>

# Conzyx

### Your AI coding workstation. On your phone.

**Real Linux. Real terminal. Real AI agents.**
Build, test and ship apps from Android. No root. No laptop.

[![Download APK](https://img.shields.io/badge/Download-APK-F97316?style=for-the-badge&logo=android&logoColor=white)](https://github.com/sunmughan/Conzyx/releases/latest/download/app-online-release.apk)
[![Play Store](https://img.shields.io/badge/Google-Play-14213D?style=for-the-badge&logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.codeair.mhe)
[![Releases](https://img.shields.io/badge/All-Releases-155EEF?style=for-the-badge&logo=github&logoColor=white)](https://github.com/sunmughan/Conzyx/releases)

![Android](https://img.shields.io/badge/Android-9%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![ARM64](https://img.shields.io/badge/CPU-ARM64-5B8DEF?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-F79009?style=flat-square)

</div>

---

## Why Conzyx

Most phone coding apps stop at an editor. Conzyx gives you the whole workstation.

| | What you get |
|---|---|
| 🤖 **AI agents** | Claude Code, DeepSeek Harness, Antigravity CLI, Codex CLI, or your own API |
| 🐧 **Real Linux** | Ubuntu terminal with Node.js, Git, Python, PHP, C, C++ and Android tools |
| ▶️ **Live terminal** | Commands run themselves in a panel inside the chat, one per project |
| ⚡ **Setup once** | One question per screen, remembered forever, never asks twice |
| 🌐 **Smart browser** | Blood reads public pages fast, Chromix handles login and live tab |
| 🔐 **Your keys** | API keys in Android secure storage, never shared with page reading |

## Setup in five steps

| Step | Screen | What happens |
|:---:|---|---|
| 1 | **Choose agent** | Five coding agents, one list |
| 2 | **Connect AI** | Nine providers, one list, Custom API included |
| 3 | **Choose tools** | Optional tools start unchecked, you decide |
| 4 | **Review setup** | Exact download size before you install |
| 5 | **Finish login** | API key or Google sign in, then you are in |

## AI providers

> Custom API · Anthropic API · OpenRouter · Claude subscription ·
> DeepSeek · Kimi · OpenCode Zen · NVIDIA NIM · OpenAI API

Bring your own key or subscription. Conzyx never resells AI access.

## How the smart browser works

```text
AI needs a page
      |
Login or live tab? ── yes ──> Chromix visible tab, you watch live
      | no
Blood Browser reads it fast ── fail ──> Chromix fallback, automatic
      |
Result goes to the AI. Site result is remembered for next time.
```

Blood Browser is new and unaudited, so Conzyx uses it only for public
pages. Passwords, payments and private accounts always stay on Chromix.

## Download

| Edition | Best for |
|---|---|
| [**Online APK**](https://github.com/sunmughan/Conzyx/releases/latest/download/app-online-release.apk) | Small app, tools download on demand |
| [**Play Store**](https://play.google.com/store/apps/details?id=com.codeair.mhe) | Easy install and updates |
| **Offline APK** | Bundled runtime for poor network, see [releases](https://github.com/sunmughan/Conzyx/releases) |

Install, open Conzyx, follow the five setup steps. First setup
downloads the core runtime and your chosen agent.

## Build from source

```bash
git clone https://github.com/sunmughan/Conzyx.git
cd Conzyx
./gradlew assembleOnlineRelease
```

JDK 17 and Android SDK required. Release builds use the Codeair
upload key, so a local build is for testing only.

## Good to know

* ARM64 phone, Android 9 or newer.
* AI providers need network and your own key or subscription.
* Found a bug? Open an issue with phone model and Conzyx version.

---

<div align="center">

**MIT License** · Built by [Sunmughan Swamy](https://codeair.tech/sunmughan-swamy)

Founder and CEO, [Codeair Software Solutions](https://codeair.tech)

</div>
