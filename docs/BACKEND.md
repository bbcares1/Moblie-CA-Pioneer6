# Backend and database

The Android app sends all requests to the [ASP.NET Core API](../backend/AndroidBackend/AndroidBackend/Program.cs) on port 5288. The API handles login and reads and writes records in MySQL. For chat and goal reviews, it also calls [FastAPI](../backend/AIService/main.py) on port 8000.

## Local setup

You’ll need the .NET 10 SDK and MySQL 8. Open PowerShell in the project folder. Use the same window for the database setup and the API so both pick up the same connection settings.

### Prepare MySQL

**If your database has a `Records` table, back it up first.** The [migration](../backend/AndroidBackend/AndroidBackend/Migrations/20270102064312_RemoveLegacyRecords.cs) drops that table without copying its rows. Transfer any records you need before upgrading. Rolling back recreates an empty table.

For a new database, run this in MySQL Workbench. Your MySQL account needs permission to create tables in the database.

```sql
CREATE DATABASE wellness_db;
```

In PowerShell, enter your MySQL credentials when prompted. Change port 3306 if needed.

```powershell
Set-Location backend/AndroidBackend
$env:DOTNET_ENVIRONMENT = "Development"
$env:ASPNETCORE_ENVIRONMENT = "Development"
$env:JWT_DEMO_PORT = "5288"
$login = Get-Credential -Message "Local MySQL account"
$db = New-Object System.Data.Common.DbConnectionStringBuilder
$db["Server"] = "127.0.0.1"
$db["Port"] = 3306
$db["Database"] = "wellness_db"
$db["User ID"] = $login.UserName
$db["Password"] = $login.GetNetworkCredential().Password
$env:JWT_DEMO_MYSQL = $db.ConnectionString
```

Run the EF Core migrations on first setup and whenever the schema changes.

```powershell
dotnet tool restore
dotnet build AndroidBackend.slnx
dotnet ef database update --project AndroidBackend
```

The session table has its own [SQL script](../backend/AndroidBackend/database/jwt.sql). Run it on `wellness_db` in Workbench or use the MySQL command line from the same PowerShell window.

```powershell
mysql -h 127.0.0.1 -P $db["Port"] -u $login.UserName -p $db["Database"] -e "source database/jwt.sql"
```

### Start the API

From `backend/AndroidBackend`, run the following command and leave it running.

```powershell
dotnet run --project AndroidBackend --launch-profile Android
```

[Connect the emulator or phone](FRONTEND.md#run-on-an-emulator-or-phone) and create an account in Wello.

If the API prints temporary accounts at startup, it didn’t pick up `JWT_DEMO_MYSQL`. Login tests will work, but record requests will return HTTP 503. Stop the API, set the connection again and restart it in the same window.

### Chat and goal review

Open a second PowerShell window in the project folder. Use Python 3.12 for the initial setup.

```powershell
Set-Location backend/AIService
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

Put your key after `OPENROUTER_API_KEY=` in `.env` and save it. Keep [`.env.example`](../backend/AIService/.env.example) blank. The key stays on the computer running FastAPI.

Run this from `backend/AIService` each time you start FastAPI. Restart it if you change the key.

```powershell
.\.venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Our [OpenRouter client](../backend/AIService/services/openrouter.py) tries `nvidia/nemotron-3.5-lightning:free` first. If the model times out, hits a rate limit or returns an unusable response, the client can retry once with the paid model, `nvidia/nemotron-3.5-lightning`. A goal review may need several calls, so set a spending limit on your key.

[ChatService](../backend/AndroidBackend/AndroidBackend/Services/ChatService.cs) sends the question with the user’s goals, seven days of daily totals and up to five previous exchanges. The phone keeps the conversation in memory.

[AgentService](../backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) runs the tools that the model requests. FastAPI receives the goals and summary figures. The API holds a suggestion for up to ten minutes while the user decides whether to save it.

## Routes

All paths start with `/api`. Registration and login are public. Send `Authorization: Bearer <token>` for the remaining app requests. The API takes the user ID from the authenticated session.

| Path | Method | Purpose |
| --- | --- | --- |
| `/account/register` | POST | Create an account with a name, account number and password |
| `/account/login` | POST | Sign in and get a token |
| `/auth/me` | GET | Check the session and expiry time |
| `/auth/admin` | GET | Check admin access. A regular account gets HTTP 403 and stays signed in. |
| `/auth/logout` | POST | Revoke the current session |
| `/profile/me` | GET, PUT | Read or save the display name, height, weight and daily goals |
| `/dashboard/today?offsetMinutes=480` | GET | Today's totals using the device time offset, here UTC+8 |
| `/log-record` | POST | Save one or more of `sleepHours`, `exerciseMinutes` and `calories` for a date |
| `/sleep`, `/exercise`, `/meals` | GET, POST | List or create entries in a category |
| `/sleep/{id}`, `/exercise/{id}`, `/meals/{id}` | GET, PUT, DELETE | Read, edit or delete an entry |
| `/meals/{id}/photo` | GET | Load an optional meal photo |
| `/chat` | POST | Ask a question about wellness or recent records |
| `/agent/review` | POST | Review sleep and exercise against the current goals |
| `/agent/proposals/{id}` | POST | Accept or dismiss the proposal with `approved` set to true or false |
| `/agent/recommendations` | GET | List saved suggestions, newest first |

## Stored data

[WellnessDbContext](../backend/AndroidBackend/AndroidBackend/Data/WellnessDbContext.cs) maps accounts to `users` and personal settings to `user_profiles`. The `ProfileId` on `sleep_records`, `exercise_records` and `meal_records` refers to `users.UserId`. Meals can include a JPEG or PNG up to 2 MB. Sleep and exercise use a deletion flag. Deleting a meal removes the row and its photo.

Sleep and exercise have daily limits of 24 hours and 1,440 minutes. The API locks the user's row while it checks the total and saves the change. This also covers a quick log and a category entry submitted at the same time.

The [session store](../backend/AndroidBackend/AndroidBackend/Security/MySqlJwtSessions.cs) tracks token IDs in `jwt_sessions`. A successful logout revokes the session. Approved suggestions are stored in `recommendations` and remain available at the next login.

## Tests

| What to check | Run from | Command |
| --- | --- | --- |
| Login, token expiry and logout | Project root | `python tests/check_jwt.py` |
| Chat and agent behaviour without live model calls | `backend/AIService` | `.\.venv\Scripts\python.exe -m unittest` |

The [sleep](../tests/check_sleep.py) and [daily summary](../tests/check_daily_summary.py) tests write records. Use a separate test database.

1. Repeat the [MySQL setup](#prepare-mysql) with an empty test database. Use its name in the connection settings and when running `jwt.sql`.
2. From `backend/AndroidBackend`, run `dotnet run --project AndroidBackend --no-launch-profile -- --seed-test-users`. Keep the two passwords it prints, then [start the API](#start-the-api).
3. In a second window, set the same database connection and port. Set `SLEEP_TEST_PASSWORD_1` and `SLEEP_TEST_PASSWORD_2` to the passwords for STUDENT1 and STUDENT2.
4. From the project root, run `python tests/check_sleep.py` and `python tests/check_daily_summary.py`. The second test also checks simultaneous exercise submissions and the totals sent to chat.

[Project overview](../README.md) · [Android app](FRONTEND.md)
