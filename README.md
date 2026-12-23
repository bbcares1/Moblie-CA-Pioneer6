# Pioneer6 · Wellness

**SA4108 · dv integration baseline** — One Kotlin/XML Android app, one ASP.NET Core 10 API and one MySQL schema. The FastAPI folder is a scaffold.

| I want to… | Start here |
|---|---|
| Check login without MySQL | Start one Android emulator, run `.\Run-JWT.cmd` from the root, then run **app** in Android Studio using the temporary credentials. |
| Read and edit records | Follow [fresh MySQL setup](BACKEND.md#fresh-isolated-mysql-setup). Set the database connection in the same terminal used to start the API. |
| Work on an Android screen | [Frontend guide](FRONTEND.md) · [Android Studio project](frontend/AndroidApp) |
| Work on the API or database | [Backend guide](BACKEND.md) · [.NET solution](backend/AndroidBackend/AndroidBackend.slnx) |
| Find existing team contributions | [Temporary handover](INTEGRATION_HANDOVER.md) |

**Available** — account login, JWT role and session checks, logout, dashboard, filtered history and owner-scoped edits for sleep, exercise and meals. Profile/goal changes and daily previews are local to the session.

**Pending** — signup, record creation and deletion, durable profile/goals, chatbot and agent. An empty database has no history. See the isolated test fixtures in the backend guide.

Use feature branches based on the published `dv` for subsequent work. Review changes through pull requests into `dv`. Keep `main` for a team-approved release.
