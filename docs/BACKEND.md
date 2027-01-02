# Backend and database

The Android app calls [ASP.NET Core](../backend/AndroidBackend/AndroidBackend/Program.cs) on port 5288. This API authenticates requests, reads and writes MySQL, and calls [FastAPI](../backend/AIService/main.py) on port 8000 for chat and goal reviews. Both services listen on the development computer.

## Local setup

Use the .NET 10 SDK, MySQL 8 and PowerShell. Start at the repository root. Keep this terminal open so the API uses the same database settings as the migration.

### Prepare MySQL

**Upgrading an existing database?** The [RemoveLegacyRecords migration](../backend/AndroidBackend/AndroidBackend/Migrations/20270102064312_RemoveLegacyRecords.cs) drops `Records` without copying its rows. Back up the old table and transfer any records you need before upgrading. Rolling back only recreates an empty table.

For a fresh install, create an empty schema in MySQL Workbench. The example uses `wellness_db` and a local MySQL account with permission to create tables in it.

```sql
CREATE DATABASE wellness_db;
```

In PowerShell, enter your MySQL username and password when prompted. Adjust the port if your server uses a different one.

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

Run the migrations once and again when the schema changes. [jwt.sql](../backend/AndroidBackend/database/jwt.sql) creates the session table separately. Run it against the same schema in Workbench or use the MySQL command below.

```powershell
dotnet tool restore
dotnet build AndroidBackend.slnx
dotnet ef database update --project AndroidBackend
mysql -h 127.0.0.1 -P 3306 -u $login.UserName -p wellness_db -e "source database/jwt.sql"
```

### Start the API

From `backend/AndroidBackend`, run the following command and leave it running.

```powershell
dotnet run --project AndroidBackend --launch-profile Android
```

[Connect Android](FRONTEND.md#run-on-an-emulator-or-phone) and create an account in the app. When starting from a new terminal, repeat the PowerShell connection settings above. Without `JWT_DEMO_MYSQL` the Android launch profile uses temporary accounts for login tests. Record storage will return HTTP 503.

### Chat and goal review

Use Python 3.12. In a second terminal at the repository root, install the dependencies and create the local settings file.

```powershell
Set-Location backend/AIService
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

Set `OPENROUTER_API_KEY` in `backend/AIService/.env`. Keep the key on the server and leave [the example file](../backend/AIService/.env.example) blank. Use a development key with a spending limit. Restart FastAPI after changing the key.

```powershell
.\.venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Both features use the same [OpenRouter client](../backend/AIService/services/openrouter.py). Each model call tries `nvidia/nemotron-3.5-lightning:free` first. A timeout, rate limit, service error or unusable response can trigger one paid attempt with `nvidia/nemotron-3.5-lightning`. A review can take several calls. Access or credit errors stop the request.

- **Chat.** [ChatService](../backend/AndroidBackend/AndroidBackend/Services/ChatService.cs) builds the prompt from the current goals, daily totals for the last seven days and up to five previous exchanges. The phone keeps the chat in memory.
- **Goal review.** [AgentService](../backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) executes the selected tools for the signed-in user. FastAPI receives goals and summary statistics. A proposed habit stays in memory for up to ten minutes. Approving it saves the recommendation in MySQL. Dismissing it discards the proposal.

## Routes

All paths start with `/api`. Registration and login are public. Send `Authorization: Bearer <token>` for the remaining app requests. The API takes the user ID from the authenticated session.

| Path | Method | Purpose |
| --- | --- | --- |
| `/account/register`, `/account/login` | POST | Register or sign in with an account number and password |
| `/auth/me`, `/auth/logout` | GET, POST respectively | Check the session or revoke it |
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

From the repository root, `python tests/check_jwt.py` starts a separate API for login, expiry and logout checks. From `backend/AIService`, run `.\.venv\Scripts\python.exe -m unittest` for the chat and agent tests. These tests use no OpenRouter credit.

For the [sleep](../tests/check_sleep.py) and [daily summary](../tests/check_daily_summary.py) tests, use a separate empty test schema with the migrations and session table applied. Before starting the API, run `dotnet run --project AndroidBackend --no-launch-profile -- --seed-test-users` from `backend/AndroidBackend` with the development settings above. Keep the two generated passwords for this run.

Start the API as above. In another terminal with the same test database settings, set `SLEEP_TEST_PASSWORD_1` and `SLEEP_TEST_PASSWORD_2` to the corresponding passwords. From the repository root, run `python tests/check_sleep.py` and `python tests/check_daily_summary.py`. The latter also checks concurrent exercise submissions and the data sent to chat.

[Project overview](../README.md) · [Android app](FRONTEND.md)
