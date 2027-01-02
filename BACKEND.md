# Backend development guide

**Pioneer6 · dv** &nbsp; / &nbsp; [Start here](README.md) · [Android](FRONTEND.md) · [API source](backend/AndroidBackend/AndroidBackend)

One ASP.NET Core process handles account login, sessions, reading saved records and updating them. Dashboard and Chat share [DailySummaryService](backend/AndroidBackend/AndroidBackend/Services/DailySummaryService.cs). Chat and goal review both use [FastAPI and OpenRouter](#run-the-wellness-agent).

## Run locally

Use Windows PowerShell from the repository root. Install the .NET 10 SDK. The solution lives at [AndroidBackend.slnx](backend/AndroidBackend/AndroidBackend.slnx). NuGet restores EF Core and JWT Bearer 10.0.16, MySql.EntityFrameworkCore 10.0.12 and MySqlConnector 2.6.1. The last library is used for parameterised session SQL. The Android connection uses SDK platform-tools.

```powershell
dotnet restore backend/AndroidBackend/AndroidBackend.slnx
dotnet build backend/AndroidBackend/AndroidBackend.slnx
```

### Start the API

From the repository root, run the integrated project and keep its terminal open.

```powershell
dotnet run --project backend/AndroidBackend/AndroidBackend --launch-profile Android
```

The [Android launch profile](backend/AndroidBackend/AndroidBackend/Properties/launchSettings.json) is first, so plain `dotnet run` in `backend/AndroidBackend/AndroidBackend` also works. Select **Android** in Visual Studio or **Terminal → Run Task → Run Android backend** in VS Code. JWT runs inside the same API. **Ctrl+C** stops it.

| Mode | What to do | Expected behaviour |
|---|---|---|
| Quick login | Use a fresh development terminal with no `JWT_DEMO_MYSQL`. | The API prints temporary credentials for student1, student2 and admin. Login, profile claims, roles, preview and logout work. Authenticated history and writes return 503. |
| Development with MySQL | Configure the test database below. Run the command above in the **same PowerShell session**. A VS Code task launched separately does not inherit variables set only inside a terminal. | Only database users can sign in. Database sessions, lists, details and edits are available. |
| Configured normal host | Omit `JWT_DEMO_PORT`. Supply `ConnectionStrings__Wellness` and `JWT_SECRET` and configure HTTPS. Run `dotnet run --project backend/AndroidBackend/AndroidBackend --no-launch-profile`. | No temporary accounts. Configure Android's release URL separately. Deployment has not been tested. |

The Android profile listens on `127.0.0.1:5288`. Follow [device setup](FRONTEND.md#run-the-app) once per connection. Starting the API alone does not forward the port.

### Fresh isolated MySQL setup

Use a separate empty development database. These steps were tested on MySQL 8.0.46. Existing branches used different table layouts. Reconcile existing data separately before applying any migration to a shared schema.

1. In MySQL create an empty schema, for example `CREATE DATABASE pioneer6_dv_test;`. Use a local development user with schema access and DDL privileges for setup. In PowerShell, start at the repository root and set the connection for this process only. Substitute your local host, port and username if different.

```powershell
Set-Location backend/AndroidBackend
$env:DOTNET_ENVIRONMENT = "Development"
$env:ASPNETCORE_ENVIRONMENT = "Development"
$env:JWT_DEMO_PORT = "5288"
$login = Get-Credential -UserName "pioneer6_dev" -Message "MySQL development account"
$db = New-Object System.Data.Common.DbConnectionStringBuilder
$db["Server"] = "127.0.0.1"
$db["Port"] = 3306
$db["Database"] = "pioneer6_dv_test"
$db["User ID"] = $login.UserName
$db["Password"] = $login.GetNetworkCredential().Password
$env:JWT_DEMO_MYSQL = $db.ConnectionString
dotnet tool restore
dotnet restore AndroidBackend.slnx
dotnet ef database update --project AndroidBackend
```

2. Apply [database/jwt.sql](backend/AndroidBackend/database/jwt.sql) to that same schema using MySQL Workbench, or from `backend/AndroidBackend` with the MySQL CLI on PATH.

```powershell
mysql -h 127.0.0.1 -P 3306 -u pioneer6_dev -p pioneer6_dv_test -e "source database/jwt.sql"
```

3. Choose one way to sign in. To register in the app, skip the seed command, return to the repository root and [start the API](#start-the-api) in the same terminal. To create two test users in an empty database instead, run the commands below. Keep the generated passwords locally. The database-backed API does not print them again.

```powershell
dotnet run --project AndroidBackend --no-launch-profile -- --seed-test-users
Set-Location ../..
dotnet run --project backend/AndroidBackend/AndroidBackend --launch-profile Android
```

4. Sign in with your registered account or a seeded account. Fresh history is empty. Add entries in Records or use these **optional test fixtures** for STUDENT1 in the new disposable schema. Run once after seeding, using the correct test date for the device.

```sql
USE pioneer6_dv_test;
INSERT INTO sleep_records (ProfileId, Date, SleepHours, Deleted, CreatedAt, UpdatedAt)
SELECT UserId, CURRENT_DATE(), 7.5, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP() FROM users WHERE AccountNumber = 'STUDENT1';
INSERT INTO exercise_records (ProfileId, Date, Activity, ExerciseMinutes, Deleted, CreatedAt, UpdatedAt)
SELECT UserId, CURRENT_DATE(), 'Walking', 25, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP() FROM users WHERE AccountNumber = 'STUDENT1';
INSERT INTO meal_records (ProfileId, Date, Name, Calories)
SELECT UserId, CURRENT_DATE(), 'Test lunch', 475 FROM users WHERE AccountNumber = 'STUDENT1';
```

Sign out, then sign in as STUDENT2. The first account's entries should be absent. In a future shell set the environment again, omit seeding and [start the API](#start-the-api). Never commit local connection values, passwords, access tokens, provider keys or Android SDK paths.

## Application flow

[Program.cs](backend/AndroidBackend/AndroidBackend/Program.cs) registers the context, controllers, scoped services, password hasher and JWT validation. Authentication runs before authorization. The fallback policy protects controllers unless explicitly anonymous. Registration, login and the MVC starter pages allow anonymous access.

```mermaid
sequenceDiagram
    participant Phone as Android
    participant API as ASP.NET Core
    participant DB as MySQL
    Phone->>API: POST /api/account/login
    API->>DB: Find normalised account number
    API->>API: Verify password hash and sign JWT
    API->>DB: Insert active jti
    API-->>Phone: Login response with token
    Phone->>API: GET history with Bearer token
    API->>DB: Check jti and owner, then query own rows
    API-->>Phone: List of records
    Phone->>API: PUT updated fields with Bearer token
    API->>DB: Update by id, owner and category
    API-->>Phone: 204 or 404
    Phone->>API: POST logout
    API->>DB: Remove this jti
    API-->>Phone: 204
```

| Folder | Responsibility |
|---|---|
| Controllers | Request routing, response status and authenticated ownership |
| DTOs | Login JSON, retrieval projections and update input validation |
| Services | AuthService verifies the password, JwtService issues and revokes, UpdateService applies filtered writes |
| Data, Models, Migrations | One WellnessDbContext, users, records, meals and ordered EF migration history |
| Security | JWT bearer configuration, profile claim access and two IJwtSessions implementations |
| ../database | ADO.NET session table script, separate from EF migrations |
| Prompts, ../../AIService | Wellness chat prompt and local FastAPI service |

## Database model

```mermaid
erDiagram
    users ||--o{ Records : owns
    users ||--o{ sleep_records : owns
    users ||--o{ exercise_records : owns
    users ||--o{ meal_records : owns
    users ||..o{ jwt_sessions : identifies
    users {
        int UserId PK
        varchar AccountNumber UK
        varchar PasswordHash
        datetime CreatedAt
        datetime UpdatedAt
    }
    Records {
        int Id PK
        int ProfileId FK
        date Date
        double SleepHours
        string Activity
        int ExerciseMinutes
        string Notes
        bool Deleted
    }
    sleep_records {
        int Id PK
        int ProfileId FK
        date Date
        double SleepHours
        bool Deleted
    }
    exercise_records {
        int Id PK
        int ProfileId FK
        date Date
        string Activity
        int ExerciseMinutes
        bool Deleted
    }
    meal_records {
        int Id PK
        int ProfileId FK
        date Date
        string Name
        int Calories
    }
    jwt_sessions {
        char jti PK
        int profile_id
        datetime expires_utc
    }
```

- `users.UserId` is the JWT `profileId`. `user_profiles` stores measurements and daily goals. `recommendations` stores approved suggestions. The session link is logical, with no foreign key in `jwt.sql`. Account numbers are unique and normalised to uppercase on lookup.
- The integration migration restores user ID auto-increment after an earlier rename. It creates owner foreign keys for Records and Meals with restricted deletion. EF converts DateOnly to the provider's DateTime representation while retaining SQL DATE and ISO date JSON.
- Apply EF migrations through `AddProfileDailyGoals` before starting this version. Check existing databases for manually created tables first. The migration leaves legacy `Records` intact and does not copy its rows. The old `/api/records/*` routes still access that table. Entries saved only there stay out of the new history, dashboard and chat.
- Dashboard and Chat aggregate `sleep_records`, `exercise_records` and `meal_records` by signed-in profile and calendar date. Sleep and exercise exclude soft-deleted rows. Meal deletion removes the row. Missing values return `null` and a saved zero returns `0`.
- Do not apply the old standalone retrieval project's InitialCreate on top of this migration chain. An existing standalone database needs a team-reviewed import plan.

## API reference

Paths are relative to the API host. `{id}` is a positive row ID. Lists are sorted newest first. Clients must never choose the owner by supplying `profileId`. Use `Authorization: Bearer <token>` for protected requests.

| Feature | Method | Route | Request | Response | JWT | Controller | Status |
|---|---|---|---|---|---|---|---|
| Registration | POST | /api/account/register | Names, account number, password | Registered account | No | Login | MySQL |
| Account login | POST | /api/account/login | accountNumber, password | 200 LoginResponse | No | Login | Working |
| Login alias | POST | /api/auth/login | username or accountNumber, password | 200 LoginResponse | No | Login | Working |
| Session | GET | /api/auth/me | — | profileId, username, role, expiresAt | Yes | Jwt | Working |
| Admin check | GET | /api/auth/admin | — | 200 message or 403 | ADMIN | Jwt | Demo role only |
| Logout | POST | /api/auth/logout | — | 204 | Yes | Login | Working |
| Dashboard | GET | /api/dashboard/today?offsetMinutes=480 | Device offset in minutes (−840 to 840) | DailySummary | Yes | Dashboard | MySQL |
| Chat | POST | /api/chat | Message, offset, goals, history | ChatResponse | Yes | Chat | OpenRouter |
| Goal review | POST | /api/agent/review | Sleep and exercise goals, offset | ReviewResult | Yes | Agent | MySQL + OpenRouter |
| Decide | POST | /api/agent/proposals/{id} | approved | 204 or 404 | Yes | Agent | Single use |
| Saved suggestions | GET | /api/agent/recommendations | — | List | Yes | Agent | MySQL |
| Profile | GET, PUT | /api/profile/me | PUT name, height, weight and goals | Profile | Yes | Profile | MySQL |
| Quick log | POST | /api/log-record | Date and selected measurements | 204 | Yes | LogRecord | MySQL |
| Sleep | GET, POST | /api/sleep | POST date, sleepHours | List or created record | Yes | Sleep | MySQL |
| Sleep | GET, PUT, DELETE | /api/sleep/{id} | PUT date, sleepHours | Record or 204 on delete | Yes | Sleep | MySQL |
| Exercise | GET, POST | /api/exercise | POST date, activity, exerciseMinutes, optional notes | List or created record | Yes | Exercise | MySQL |
| Exercise | GET, PUT, DELETE | /api/exercise/{id} | PUT exercise fields | Record or 204 on delete | Yes | Exercise | MySQL |
| Legacy sleep | GET | /api/records/sleep | — | SleepRecordDto[] | Yes | Records | MySQL |
| Legacy exercise | GET | /api/records/exercise | — | ExerciseRecordDto[] | Yes | Records | MySQL |
| Record detail | GET | /api/records/{id} | — | WellnessRecord | Yes | Records | MySQL |
| Meals | GET, POST | /api/meals | POST date, calories, optional meal details and photo | List or created meal | Yes | Meals | MySQL |
| Meal detail | GET, DELETE | /api/meals/{id} | — | Meal or 204 on delete | Yes | Meals | MySQL |
| Legacy sleep | PUT | /api/records/sleep/{id} | date, sleepHours | 204 | Yes | Update | MySQL |
| Legacy exercise | PUT | /api/records/exercise/{id} | date, activity, exerciseMinutes | 204 | Yes | Update | MySQL |
| Nutrition | PUT | /api/meals/{id} | date, name, calories | 204 | Yes | Update | MySQL |

Example login exchange, with sensitive values omitted.

```json
{"accountNumber":"STUDENT1","password":"<local password>"}
```

```json
{"success":true,"message":"Login successful","userId":1,"accountNumber":"STUDENT1","token":"<signed JWT>"}
```

Example GET response and corresponding PUT body for sleep. The same date format applies to all three categories.

```json
[{"id":1,"profileId":1,"date":"2026-12-23","sleepHours":7.5,"notes":null,"deleted":false}]
```

```json
{"date":"2026-12-23","sleepHours":8}
```

A sleep update accepts 0–24 hours, exercise requires an activity and at least one minute, and meals require a name and non-negative calories. The phone reloads history after a successful edit. A 400 indicates invalid input. A 401 means credentials failed or the session is absent, expired or revoked. A 403 retains the session. A missing, deleted, wrong-category or other user's row returns 404 for a targeted update. The no-database demo returns 503 for an authenticated Dashboard request.

## Security and configuration

`AuthService.LoginAsync` verifies ASP.NET Identity hashes before `JwtService.GenerateToken` signs an HS256 JWT. The subject is the account, role comes from the server, and profileId, jti, iat, nbf and exp identify the session and lifetime. `JwtAuthenticationFilter` configures validation of signature, issuer WellnessApi, audience WellnessApp, time and active owner/session. Server logout removes only the current jti. Offline device-only sign-out cannot revoke a remote session.

| Setting | Meaning |
|---|---|
| DOTNET_ENVIRONMENT / ASPNETCORE_ENVIRONMENT | Development plus a demo port activates the loopback demo |
| JWT_DEMO_PORT | 5288 in the Android launch profile, 0 for isolated API checks |
| JWT_DEMO_MYSQL | Optional dedicated test database. If supplied, the demo uses database accounts and sessions exclusively. |
| JWT_DEMO_SECONDS | Optional demo lifetime override, default 1800 |
| ConnectionStrings__Wellness | Normal host database configuration |
| JWT_SECRET | Supply a private random server key of at least 32 bytes for normal hosting. Demo generates a fresh key at startup, so restart invalidates old tokens even with MySQL. |
| AI__FastApiUrl | FastAPI for chat and goal review, default http://127.0.0.1:8000/ |

All current database accounts have role USER. Only the in-memory demo supplies an admin. Do not infer a role from a submitted name.

## Extend and test

Follow the existing controller → service → context flow. Define an input DTO with validation, use `User.ProfileId()` after authentication and include ownership in the database predicate. Example from the update service below.

```csharp
private IQueryable<WellnessRecord> OwnedRecord(int id, int profileId) =>
    db.Records.Where(r => r.Id == id && r.ProfileId == profileId && !r.Deleted);
```

Register new services in Program.cs, mirror the JSON in a Kotlin data class, add the Retrofit route and repository method, then add success and permission-denial tests. Return an empty list for a valid empty history. Test with two distinct users and check the actual database after a write.

On a freshly migrated disposable database with two seeded accounts and empty history, run `dotnet build backend/AndroidBackend/AndroidBackend.slnx` from the repository root. Set `JWT_DEMO_MYSQL` and the same `SLEEP_TEST_PASSWORD_1` and `SLEEP_TEST_PASSWORD_2` variables used by the sleep test. Run `python tests/check_daily_summary.py` before adding sample rows. This launches a private API and a local stub that checks chat context and record isolation. It creates and deletes test entries, including soft-deleted rows.

Run `python tests/check_jwt.py` from the repository root with Python 3.10+ and .NET 10. It starts private memory-only hosts and tests both login paths, invalid tokens, roles, expiry, revocation, independent sessions and unavailable record storage. This test does not cover MySQL. For the DB path use the isolated setup, verify both accounts, change all three entries via Android, refresh, and confirm persisted values and logout. See [Android tests](FRONTEND.md#verify-a-change).

<a id="run-the-wellness-agent"></a>

### Run chat and goal review

Both features use the same [OpenRouter key](https://openrouter.ai/settings/keys). On a computer already set up for goal review, just save your key in `backend/AIService/.env` and restart FastAPI. Each developer uses their own key. Use fictional test data.

**Cost** · [FastAPI](backend/AIService/services/openrouter.py) tries `nvidia/nemotron-3.5-lightning:free` first. A timeout, model outage, rate limit or malformed answer can trigger one paid attempt on `nvidia/nemotron-3.5-lightning` for that turn. One review may need several turns. Paid routing prefers cheaper endpoints and caps rates at $0.06 per million input tokens and $0.20 per million output tokens. Set a [key spending limit](https://openrouter.ai/settings/keys) to control total spend. No additional model settings are needed.

**1. Start MySQL and the .NET API.** Start in the repository root in PowerShell.

- **New database** — follow [Fresh isolated MySQL setup](#fresh-isolated-mysql-setup) through step 3, including `database/jwt.sql`. Quick login without MySQL cannot read records or save suggestions.
- **Existing development database** — stop your previous API process. In the terminal with your local `JWT_DEMO_MYSQL` connection, run the commands below. They apply pending migrations including `AddRecommendations` and `AddProfileDailyGoals` and start the API. Keep this terminal open.

```powershell
Set-Location backend/AndroidBackend
$env:DOTNET_ENVIRONMENT = "Development"
$env:ASPNETCORE_ENVIRONMENT = "Development"
$env:JWT_DEMO_PORT = "5288"
dotnet tool restore
dotnet ef database update --project AndroidBackend
dotnet run --project AndroidBackend --launch-profile Android
```

**2. Set up FastAPI.** Open a second PowerShell terminal at the repository root. Run this once and repeat the install command when requirements change.

```powershell
Set-Location backend/AIService
if (!(Test-Path .venv)) { py -3.12 -m venv .venv }
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

In the editor, paste your own key after `OPENROUTER_API_KEY=`, save as `.env` beside `main.py`, then close the editor. Leave [the template](backend/AIService/.env.example) empty. Never send your key to the group, put it in Android, or include `.env` in the submission ZIP.

**3. Start FastAPI** in that same terminal. Keep it open. On later runs, open PowerShell in `backend/AIService` and run just this command after starting MySQL and the API.

```powershell
.\.venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000
```

On macOS or Linux, use `python3.12 -m venv .venv`, `.venv/bin/python` for Python commands and `cp -n .env.example .env` to create the file. Restart FastAPI after changing the key. A process environment variable takes precedence over the file. For a shared deployment, the operator sets one approved `OPENROUTER_API_KEY` in the server environment.

**4. Test on Android.** Open `frontend/AndroidApp` in Android Studio, start a device and [forward port 5288](FRONTEND.md#run-the-app). Run **app**, sign in and add entries under **Records** for today and the previous two days. For example, use sleep values of 5, 6 and 5.5 hours and exercise values of 40, 32 and 30 minutes. Ask **How active was I today?** and check the answer against the 40 minutes logged. With goals of 8 hours and 30 minutes, tap **AI → Analyse my wellness**. Look for a sleep suggestion. Save it and reopen **View saved recommendations**. Dismiss leaves the suggestion unsaved.

| What you see | What to check |
| --- | --- |
| Missing or invalid key | Check the filename and key, including any existing environment variable, then restart FastAPI. The rest of the app still works without this key. |
| AI is busy | Wait before trying again. Check the service log, available credit and key limit. |
| Review service unavailable | Check the FastAPI terminal, port 8000 and internet access. |
| Records unavailable | Check the MySQL connection, the migrations and the terminal that started the API. |
| More entries needed | Log each metric on three different dates. Missing days are excluded from the mean. |

**How it works**

The phone sends session goals and time offset to `POST /api/agent/review`. The .NET API reads only the signed-in user's records. The [FastAPI agent](backend/AIService/routers/agent_router.py) sends numeric goals and aggregate statistics to OpenRouter, excluding personal notes, account IDs and login tokens. It can extend a three-day check to seven days. Suggestions require an average below the target over at least three logged days.

The [API](backend/AndroidBackend/AndroidBackend/Controllers/AgentController.cs) holds a suggestion for ten minutes in the current session. `POST /api/agent/proposals/{id}` accepts a single decision (`approved` true or false). Only approval creates a row. `GET /api/agent/recommendations` returns the signed-in account's saved suggestions, newest first.

<a id="run-the-local-chatbot"></a>

### Chat

Use the same running FastAPI process on loopback. Android only calls .NET. FastAPI has no public authentication.

`POST /api/chat` requires the active bearer session. Example request body for UTC+8:

```json
{
  "message": "How close am I to my exercise goal today?",
  "offsetMinutes": 480,
  "goals": {"sleepHours": 8, "exerciseMinutes": 30, "calories": 2000},
  "history": []
}
```

The response contains `reply` and `requestId`. Debug Logcat (tag `WellnessChat`), .NET and Uvicorn use the same request ID. The service logs provider status without message contents. A 401 ends an expired session. Check FastAPI and OpenRouter access on 502, saved storage on 503, and model latency on 504. Retry after restoring the service.

[ChatService](backend/AndroidBackend/AndroidBackend/Services/ChatService.cs) requests seven calendar days ending today from the same [DailySummaryService](backend/AndroidBackend/AndroidBackend/Services/DailySummaryService.cs) that supplies today's Dashboard card values. Both requests use the phone's UTC offset. [PromptService](backend/AndroidBackend/AndroidBackend/Services/PromptService.cs) calculates averages over days with entries, including recorded zeroes. Only those figures, app goals, the question and up to five recent question/reply pairs go to OpenRouter. Keep personal information out of chat. The app keeps chat in memory and stores only approved recommendations in MySQL.

**Smoke test** · Ask about sleep on an account with saved records, then ask “What about today?” Change a goal, save a new record and ask again. Check that only the new goal and saved records count. Rotate, switch tabs, log out, then sign in as an empty account and verify that old messages and measurements are absent. Stop FastAPI and send a question to check Retry.

Run the AI tests from `backend/AIService` with `.\.venv\Scripts\python.exe -m unittest discover -v`. They simulate provider responses and need no key or credit.

### AI and course references

YK *2 RAG*, pp. 6–7, covers structured retrieval. *3 LLM Application Integration*, pp. 5–15, illustrates the FastAPI router and service. Workshop 2, pp. 2–4, connects retrieval, API access and JWT. The implementation uses the existing MySQL tables and OpenRouter.

- Backend/Vincent, MVC and Conventions plus Entity Framework Core pp. 26–32 cover controllers, DbContext, DbSet and service registration. Compare ADO.NET parameterised SQL with MySqlJwtSessions.
- Backend/YK, 4 JWT pp. 25, 27 and 33 and the archives `4 JWTDemo1.zip` and `5 secure-api.zip` demonstrate signing and bearer validation. The active-session check adds immediate revocation.
- [API walkthrough](https://github.com/darryl1975/APIwalkthrough20261214) demonstrates controller, service and DTO separation in Java. Here ASP.NET Core provides the same roles. The YK FastAPI car-rental archive shows a router and chatbot bridge. The five-turn context follows the chatbot memory example.

The goal review follows the Day 1 agent loop. Each model turn requests tools or stops. [AgentService](backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) runs permitted lookups and returns the observations with their call IDs. A save request pauses for user approval.
