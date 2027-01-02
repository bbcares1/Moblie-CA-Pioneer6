# Pioneer6 · Wellness

**SA4108 · Wellness** — One Kotlin/XML Android app, one ASP.NET Core 10 API and one MySQL schema. Chat and goal review share one FastAPI service and one OpenRouter key.

**[CA checklist by developer](CA_CHECKLIST.md)** · **[Project overview and file guide](OVERVIEW.md)**

**Upgrading an existing database?** [Check the legacy Records table](BACKEND.md#existing-databases) before applying migrations. The latest migration drops it without copying its rows.

## Run locally

**Using the AI tab?** Follow [Chat and goal review setup](BACKEND.md#run-the-wellness-agent). If FastAPI is already installed, set `OPENROUTER_API_KEY` in `backend/AIService/.env` and restart FastAPI. No model download or Android configuration is required.

**Cost** · Each request tries the free model first. A retry on the paid model can use your OpenRouter credit. Set a spending limit on your personal key. Use test data only.

1. Start an emulator or connect a USB debugging device. Open this repository in VS Code and [frontend/AndroidApp](frontend/AndroidApp) in Android Studio.
2. In VS Code choose **Terminal → Run Task → Run Android backend**. In a terminal the equivalent is `dotnet run --project backend/AndroidBackend/AndroidBackend --launch-profile Android`. Keep it running.
3. Run **Connect Android device** from the same task menu, then run **app** in Android Studio. See [device setup](FRONTEND.md#run-the-app) for a custom SDK path or multiple devices.
4. Start [FastAPI](BACKEND.md#run-the-wellness-agent) for both AI features. Use MySQL for stored records and goal review. You can skip FastAPI for non-AI work.

## Quick links

| I want to… | Start here |
|---|---|
| Check login without MySQL | Use the accounts printed by the development API. Saved records require MySQL. |
| Read and edit records | Follow [fresh MySQL setup](BACKEND.md#fresh-isolated-mysql-setup). Start the API from the same terminal where you set the connection. |
| Work on an Android screen | [Frontend guide](FRONTEND.md) · [Android Studio project](frontend/AndroidApp) |
| Work on the API or database | [Backend guide](BACKEND.md) · [.NET solution](backend/AndroidBackend/AndroidBackend.slnx) |
| Find existing team contributions | [Original integration handover](INTEGRATION_HANDOVER.md) |

**Available** — registration, login, JWT session checks, logout, dashboard, sleep, exercise and meal records, chat and goal review. Home loads saved goals and daily totals. Chat history lasts for the session. The agent saves a recommendation only when you approve it.

Use feature branches based on the published `dv` for subsequent work. Review changes through pull requests into `dv`. Keep `main` for a team-approved release.
