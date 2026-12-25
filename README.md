# Pioneer6 · Wellness

**SA4108 · dv integration baseline** — One Kotlin/XML Android app, one ASP.NET Core 10 API and one MySQL schema. The [Chatbot tab](BACKEND.md#run-the-local-chatbot) uses a local FastAPI service and Ollama.

**[CA checklist by developer](CA_CHECKLIST.md)** · **[Project overview and file guide](OVERVIEW.md)** · **[Find my branch and handover](INTEGRATION_HANDOVER.md#find-your-branch)**

## Run locally

1. Start an emulator or connect a USB debugging device. Open this repository in VS Code and [frontend/AndroidApp](frontend/AndroidApp) in Android Studio.
2. In VS Code choose **Terminal → Run Task → Run Android backend**. In a terminal the equivalent is `dotnet run --project backend/AndroidBackend/AndroidBackend --launch-profile Android`. Keep it running.
3. Run **Connect Android device** from the same task menu, then run **app** in Android Studio. See [device setup](FRONTEND.md#run-the-app) for a custom SDK path or multiple devices.
4. For Chatbot, [start FastAPI and Ollama](BACKEND.md#run-the-local-chatbot) on the backend computer. Other tabs can run without them.

## Quick links

| I want to… | Start here |
|---|---|
| Check login without MySQL | Use the accounts printed by the development API. Saved records require MySQL. |
| Read and edit records | Follow [fresh MySQL setup](BACKEND.md#fresh-isolated-mysql-setup). Start the API from the same terminal where you set the connection. |
| Work on an Android screen | [Frontend guide](FRONTEND.md) · [Android Studio project](frontend/AndroidApp) |
| Work on the API or database | [Backend guide](BACKEND.md) · [.NET solution](backend/AndroidBackend/AndroidBackend.slnx) |
| Find existing team contributions | [Temporary handover](INTEGRATION_HANDOVER.md) |

**Available** — account login, JWT role and session checks, logout, dashboard, filtered history and owner-scoped edits for sleep, exercise and meals. Profile/goal changes and daily previews are local to the session.

**Pending** — signup, record creation and deletion, durable profile/goals and agent. An empty database has no history. See the isolated test fixtures in the backend guide.

Use feature branches based on the published `dv` for subsequent work. Review changes through pull requests into `dv`. Keep `main` for a team-approved release.
