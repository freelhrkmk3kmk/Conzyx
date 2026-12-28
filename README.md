<div align="center">

<img src="docs/conzyx-icon.png" alt="Conzyx logo" width="110"/>

# Conzyx

### Your AI coding workstation. On your phone.

Real Linux. Real terminal. Real AI agents.
Build, test and ship apps from Android. No root. No laptop.

[**Download APK**](https://github.com/sunmughan/Conzyx/releases/latest/download/app-online-release.apk) ·
[**All releases**](https://github.com/sunmughan/Conzyx/releases) ·
[**Play Store**](https://play.google.com/store/apps/details?id=com.codeair.mhe)

Android 9 or newer · ARM64 · Free and open source

</div>

---

## Why Conzyx

Most phone coding apps stop at an editor. Conzyx gives you the whole
workstation:

* **AI agents that do the work.** Claude Code, DeepSeek Harness,
  Antigravity CLI, Codex CLI, or your own API.
* **A real Linux terminal.** Ubuntu on your phone, with Node.js, Git,
  Python, PHP, C and C++, and Android build tools when you want them.
* **Commands run themselves.** When the agent runs a command, a live
  terminal panel opens inside the chat. You watch the output, the agent
  reads it, and the work continues. One terminal per project.
* **Setup once.** Pick your agent, connect your AI, choose tools, review,
  install. One question per screen. Conzyx remembers, so setup never
  asks twice.
* **A smart browser.** Blood Browser reads public pages fast. Login,
  payment and live tab work stays on Chromix, where you watch every
  step and can take over anytime.
* **Your keys stay yours.** API keys live in Android secure storage.
  Public page reading never receives your cookies or secrets.

## Setup in five steps

<p align="center">
  <img src="docs/readme/setup-agent.png" alt="Choose agent" width="240"/>
  <img src="docs/readme/setup-provider.png" alt="Connect AI" width="240"/>
  <img src="docs/readme/setup-summary.png" alt="Review setup" width="240"/>
</p>

1. **Choose agent.** Five coding agents, one list.
2. **Connect AI.** Nine providers, one list. Custom API included.
3. **Choose tools.** Optional tools start unchecked. You decide.
4. **Review setup.** See the exact download size before you install.
5. **Finish login.** API key or Google sign in, then you are in.

## AI providers

Custom API · Anthropic API · OpenRouter · Claude subscription ·
DeepSeek · Kimi · OpenCode Zen · NVIDIA NIM · OpenAI API

Bring your own key or subscription. Conzyx never resells AI access.

## Download

* **APK:** [latest release](https://github.com/sunmughan/Conzyx/releases/latest/download/app-online-release.apk)
* **Play Store:** [Conzyx on Google Play](https://play.google.com/store/apps/details?id=com.codeair.mhe)
* **Online edition** downloads tools on demand and keeps the app small.
* **Offline edition** bundles the runtime for work with poor network.

Install the APK, open Conzyx, and follow the five setup steps.
First setup downloads the core runtime and your chosen agent.

## Build from source

```bash
git clone https://github.com/sunmughan/Conzyx.git
cd Conzyx
./gradlew assembleOnlineRelease
```

You need JDK 17 and the Android SDK. Release builds are signed with
the Codeair upload key, so a local build is for testing only.

## Good to know

* ARM64 phone required. Android 9 or newer.
* AI providers need network and your own key or subscription.
* Blood Browser is new and unaudited, so Conzyx uses it only for
  public pages. Anything private stays on the visible Chromix tab.
* Found a bug? Open an issue with your phone model and Conzyx version.

## License

MIT. See [LICENSE](LICENSE).

Built by [Sunmughan Swamy](https://codeair.tech/sunmughan-swamy),
Founder and CEO, [Codeair Software Solutions](https://codeair.tech).
