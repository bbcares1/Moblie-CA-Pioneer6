# Pioneer6 · Wellness

**SA4108 · Wellness** — One Kotlin/XML Android app, one ASP.NET Core 10 API and one MySQL schema. The AI tab offers local chat and a separate goal review.

**[CA checklist by developer](CA_CHECKLIST.md)** · **[Project overview and file guide](OVERVIEW.md)** · **[Find my branch and handover](INTEGRATION_HANDOVER.md#find-your-branch)**

## Run locally

**Trying the wellness agent?** Start with the [goal review setup](BACKEND.md#run-the-wellness-agent). Each developer uses a personal OpenRouter key in `backend/AIService/.env`. The template is included. You can skip the key if you only need the other features.

1. Start an emulator or connect a USB debugging device. Open this repository in VS Code and [frontend/AndroidApp](frontend/AndroidApp) in Android Studio.
2. In VS Code choose **Terminal → Run Task → Run Android backend**. In a terminal the equivalent is `dotnet run --project backend/AndroidBackend/AndroidBackend --launch-profile Android`. Keep it running.
3. Run **Connect Android device** from the same task menu, then run **app** in Android Studio. See [device setup](FRONTEND.md#run-the-app) for a custom SDK path or multiple devices.
4. For AI, start one FastAPI process. [Goal review](BACKEND.md#run-the-wellness-agent) uses MySQL and OpenRouter. [Chat](BACKEND.md#run-the-local-chatbot) uses local Ollama.

## Quick links

| I want to… | Start here |
|---|---|
| Check login without MySQL | Use the accounts printed by the development API. Saved records require MySQL. |
| Read and edit records | Follow [fresh MySQL setup](BACKEND.md#fresh-isolated-mysql-setup). Start the API from the same terminal where you set the connection. |
| Work on an Android screen | [Frontend guide](FRONTEND.md) · [Android Studio project](frontend/AndroidApp) |
| Work on the API or database | [Backend guide](BACKEND.md) · [.NET solution](backend/AndroidBackend/AndroidBackend.slnx) |
| Find existing team contributions | [Temporary handover](INTEGRATION_HANDOVER.md) |

**Available** — registration, login, JWT session checks, logout, dashboard, sleep, exercise and meal records, chat and goal review. The review reads saved records and current session goals. Only recommendations you approve appear in your saved list. Profile edits and Home previews stay in the current Android session.

Use feature branches based on the published `dv` for subsequent work. Review changes through pull requests into `dv`. Keep `main` for a team-approved release.
