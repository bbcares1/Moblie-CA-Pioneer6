# Backend development guide

**Pioneer6 · dv** &nbsp; / &nbsp; [Start here](README.md) · [Android](FRONTEND.md) · [API source](backend/AndroidBackend/AndroidBackend)

One ASP.NET Core process handles account login, sessions, reading saved records and updating them. The dashboard gets its totals from the three lists. There is no second retrieval server. Neither FastAPI nor an LLM provider is needed to run these paths.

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
dotnet ef database update --project AndroidBackend
```

2. Apply [database/jwt.sql](backend/AndroidBackend/database/jwt.sql) to that same schema using MySQL Workbench, or from `backend/AndroidBackend` with the MySQL CLI on PATH.

```powershell
mysql -h 127.0.0.1 -P 3306 -u pioneer6_dev -p pioneer6_dv_test -e "source database/jwt.sql"
```

3. If there are no user accounts, the following opt-in development command hashes and inserts two test users. It refuses a non-empty users table. Record the two temporary passwords locally when printed. They are not printed again by the database-backed API. This is a developer fixture. Signup remains pending.

```powershell
dotnet run --project AndroidBackend --no-launch-profile -- --seed-test-users
Set-Location ../..
dotnet run --project backend/AndroidBackend/AndroidBackend --launch-profile Android
```

4. Sign in as STUDENT1 or STUDENT2. Fresh history is empty. To exercise the existing edit screens before creation is implemented, the following **optional test fixtures** are for the new disposable schema only. Run once after seeding, using the correct test date for the device. The app does not auto-populate records.

```sql
USE pioneer6_dv_test;
INSERT INTO Records (ProfileId, Date, SleepHours, Deleted)
SELECT UserId, CURRENT_DATE(), 7.5, 0 FROM users WHERE AccountNumber = 'STUDENT1';
INSERT INTO Records (ProfileId, Date, Activity, ExerciseMinutes, Deleted)
SELECT UserId, CURRENT_DATE(), 'Walking', 25, 0 FROM users WHERE AccountNumber = 'STUDENT1';
INSERT INTO Meals (ProfileId, Date, Name, Calories)
SELECT UserId, CURRENT_DATE(), 'Test lunch', 475 FROM users WHERE AccountNumber = 'STUDENT1';
```

Sign out, then sign in as STUDENT2. The first account's entries should be absent. In a future shell set the environment again, omit seeding and [start the API](#start-the-api). Never commit local connection values, passwords, access tokens, provider keys or Android SDK paths.

## Application flow

[Program.cs](backend/AndroidBackend/AndroidBackend/Program.cs) registers the context, controllers, scoped services, password hasher and JWT validation. Authentication runs before authorization. The fallback policy protects controllers unless explicitly anonymous. Login and the MVC starter pages allow anonymous access.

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
    users ||--o{ Meals : owns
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
    Meals {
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

- `users.UserId` is the JWT `profileId`. There is no separate durable profile entity. The session link is logical, with no foreign key in `jwt.sql`. Account numbers are unique and normalised to uppercase on lookup.
- The integration migration restores user ID auto-increment after an earlier rename. It creates owner foreign keys for Records and Meals with restricted deletion. EF converts DateOnly to the provider's DateTime representation while retaining SQL DATE and ISO date JSON.
- Sleep and exercise share Records. Each may occupy its own row. A combined row has a single date, so changing its date affects both views. Deleted records are filtered from reads and writes. Meals has no deletion flag.
- Do not apply the old standalone retrieval project's InitialCreate on top of this migration chain. An existing standalone database needs a team-reviewed import plan.

## API reference

Paths are relative to the API host. `{id}` is a positive row ID. Lists are sorted newest first. Clients must never choose the owner by supplying `profileId`. Use `Authorization: Bearer <token>` for protected requests.

| Feature | Method | Route | Request | Response | JWT | Controller | Status |
|---|---|---|---|---|---|---|---|
| Account login | POST | /api/account/login | accountNumber, password | 200 LoginResponse | No | Login | Working |
| Login alias | POST | /api/auth/login | username or accountNumber, password | 200 LoginResponse | No | Login | Working |
| Session | GET | /api/auth/me | — | profileId, username, role, expiresAt | Yes | Jwt | Working |
| Admin check | GET | /api/auth/admin | — | 200 message or 403 | ADMIN | Jwt | Demo role only |
| Logout | POST | /api/auth/logout | — | 204 | Yes | Login | Working |
| Sleep | GET | /api/records/sleep | — | SleepRecordDto[] | Yes | Records | MySQL |
| Exercise | GET | /api/records/exercise | — | ExerciseRecordDto[] | Yes | Records | MySQL |
| Record detail | GET | /api/records/{id} | — | WellnessRecord | Yes | Records | MySQL |
| Meals | GET | /api/meals | — | MealDto[] | Yes | Meals | MySQL |
| Meal detail | GET | /api/meals/{id} | — | Meal | Yes | Meals | MySQL |
| Sleep | PUT | /api/records/sleep/{id} | date, sleepHours | 204 | Yes | Update | MySQL |
| Exercise | PUT | /api/records/exercise/{id} | date, activity, exerciseMinutes | 204 | Yes | Update | MySQL |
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

A sleep update accepts 0–24 hours, exercise requires an activity and at least one minute, and meals require a name and non-negative calories. The phone reloads the list on 204. A 400 indicates invalid input. A 401 means credentials failed or the session is absent, expired or revoked. A 403 retains the session. A missing, deleted, wrong-category or other user's row returns 404 for a targeted update. The no-database demo returns 503 for authenticated record operations.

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
| AI__FastApiUrl | Local chatbot service, default http://127.0.0.1:8000/ |

All current database accounts have role USER. Only the in-memory demo supplies an admin. Do not infer a role from a submitted name.

## Extend and test

Follow the existing controller → service → context flow. Define an input DTO with validation, use `User.ProfileId()` after authentication and include ownership in the database predicate. Example from the update service below.

```csharp
private IQueryable<WellnessRecord> OwnedRecord(int id, int profileId) =>
    db.Records.Where(r => r.Id == id && r.ProfileId == profileId && !r.Deleted);
```

Register new services in Program.cs, mirror the JSON in a Kotlin data class, add the Retrofit route and repository method, then add success and permission-denial tests. Return an empty list for a valid empty history. Test with two distinct users and check the actual database after a write.

Run `python tests/check_jwt.py` from the repository root with Python 3.10+ and .NET 10. It starts private memory-only hosts and tests both login paths, invalid tokens, roles, expiry, revocation, independent sessions and unavailable record storage. This test does not cover MySQL. For the DB path use the isolated setup, verify both accounts, change all three entries via Android, refresh, and confirm persisted values and logout. See [Android tests](FRONTEND.md#verify-a-change).

### Run the local chatbot

Start Ollama on the backend computer. Check `ollama list` and run `ollama pull qwen3:4b` only if missing. Keep Ollama listening locally on port 11434. In a separate terminal from the repository root, use Python 3.12 and run the following commands. On Windows replace `.venv/bin/python` with `.venv/Scripts/python.exe` and `python3` with `py -3.12`.

```sh
cd backend/AIService
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt
.venv/bin/python -m uvicorn main:app --host 127.0.0.1 --port 8000
```

On subsequent runs only start Uvicorn in that directory. Keep FastAPI and Ollama on loopback. The internal FastAPI route has no public authentication. Android calls only the [signed-in .NET API](#start-the-api) through [ADB reverse](FRONTEND.md#run-the-app). For saved data use the [isolated MySQL setup](#fresh-isolated-mysql-setup), including the optional sample rows. Quick login without MySQL supports general questions and session goals. It cannot retrieve personal records.

`POST /api/chat` requires the active bearer session. Example request body for UTC+8:

```json
{
  "message": "How close am I to my exercise goal today?",
  "offsetMinutes": 480,
  "goals": {"sleepHours": 8, "exerciseMinutes": 30, "calories": 2000},
  "history": []
}
```

The response contains `reply` and `requestId`. Debug Logcat (tag `WellnessChat`), .NET and Uvicorn use the same request ID. The service logs provider status without message contents. A 401 ends an expired session. Check FastAPI and Ollama on 502, saved storage on 503, and model latency on 504. Retry after restoring the service.

[ChatService](backend/AndroidBackend/AndroidBackend/Services/ChatService.cs) filters by the validated profile ID and the seven calendar days ending today on the device. It excludes deleted records and reads only dates, sleep hours, exercise minutes and calories. [PromptService](backend/AndroidBackend/AndroidBackend/Services/PromptService.cs) computes daily totals and averages over days with entries, including recorded zeroes. Only those figures, app goals, the question and up to five recent question/reply pairs are sent to local inference. User-entered text may itself contain personal information. No chat table or cloud API key is needed. Responses are generated and may contain errors.

**Smoke test** · Ask about sleep on an account with saved records, then ask “What about today?” Change a goal, change a preview and ask again. Check that only the new goal and saved records count. Rotate, switch tabs, log out, then sign in as an empty account and verify that old messages and measurements are absent. Stop FastAPI and send a question to check Retry.

### AI and course references

YK *2 RAG*, pp. 6–7, covers structured retrieval. *3 LLM Application Integration*, pp. 5–15, illustrates the FastAPI router and service. Workshop 2, pp. 2–4, connects retrieval, API access and JWT. The implementation uses the existing MySQL tables and the local Ollama model.

- Backend/Vincent, MVC and Conventions plus Entity Framework Core pp. 26–32 cover controllers, DbContext, DbSet and service registration. Compare ADO.NET parameterised SQL with MySqlJwtSessions.
- Backend/YK, 4 JWT pp. 25, 27 and 33 and the archives `4 JWTDemo1.zip` and `5 secure-api.zip` demonstrate signing and bearer validation. The active-session check adds immediate revocation.
- [API walkthrough](https://github.com/darryl1975/APIwalkthrough20261214) demonstrates controller, service and DTO separation in Java. Here ASP.NET Core provides the same roles. The YK FastAPI car-rental archive shows a router and chatbot bridge. The five-turn context follows the chatbot memory example.

Pending features are signup, record creation/deletion, persistent profile/goals and agent. Empty controller or DTO files are reserved names, not usable API routes.
