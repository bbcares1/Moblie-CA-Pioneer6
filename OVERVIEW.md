# Pioneer6 · Project overview

**Start here** · [CA checklist by developer](CA_CHECKLIST.md) · [Run locally](README.md#run-locally) · [Android guide](FRONTEND.md) · [API and MySQL](BACKEND.md)

## At a glance

The Kotlin app loads a user's saved profile, records and goals from .NET and MySQL. Home and Chat use the same daily totals. [Chat and goal review](BACKEND.md#run-the-wellness-agent) share one OpenRouter key on the FastAPI server.

```text
Android Studio          VS Code or Visual Studio           MySQL
Kotlin and XML          ASP.NET Core 10                     Test schema
LoginActivity       →   LoginController → AuthService   →   users
TokenStorage        ←   JwtService                      →   jwt_sessions
DashboardFragment   →   DashboardController             →   daily totals
MealFormFragment    →   MealsController                 →   meal_records
SleepEditor          →   SleepController → SleepService →   sleep_records
ExerciseEditor       →   ExerciseController             →   exercise_records
AccountActivity     →   LoginController.Logout          →   revoke session
```

**Run order** · Start [the API](backend/AndroidBackend/AndroidBackend/Program.cs) with the Android profile → forward port 5288 → run [app](frontend/AndroidApp/app) in Android Studio. Use MySQL for history. With no database, temporary credentials allow sign-in and session checks.

| I want to change… | Start in Android | Follow it into .NET | Data |
|---|---|---|---|
| Login | [LoginActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) | [LoginController](backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) → [AuthService](backend/AndroidBackend/AndroidBackend/Services/AuthService.cs) | `users` |
| JWT and logout | [AccountActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/AccountActivity.kt) → [authorizedCall](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/ApiService.kt) | [JWT checks](backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs) → [JwtService](backend/AndroidBackend/AndroidBackend/Services/JwtService.cs) | `jwt_sessions` |
| Home and profile | [DashboardFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) | DashboardController and ProfileController | Daily totals and saved goals |
| Sleep and exercise | [RecordsFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordsFragment.kt) | SleepController and ExerciseController | `sleep_records`, `exercise_records` |
| Nutrition | [MealFormFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/meals/MealFormFragment.kt) | MealsController and UpdateController | `meal_records` |
| Goal review | [AgentFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/agent/AgentFragment.kt) | AgentController and AgentService | `recommendations` |
| Chatbot | [ChatFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/chat/ChatFragment.kt) | [ChatController](backend/AndroidBackend/AndroidBackend/Controllers/ChatController.cs) → [FastAPI](backend/AIService/main.py) → OpenRouter | [Setup](BACKEND.md#run-the-wellness-agent) |

[Goal review](backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) reads sleep and exercise summaries for the signed-in user. The API saves an agent suggestion only after approval.

[Main pseudocode](#main-pseudocode) · [Directory map](#directory-map) · [Android](#android) · [Backend](#backend) · [Database](#database) · [Tests](#tests) · [AI](#ai-features) · [Supporting files](#supporting-files)

## Main pseudocode

**Example** · Editing sleep hours in Records. Exercise has its own editor. Both check the daily limit before saving.

```mermaid
sequenceDiagram
    participant App as History and editor
    participant API as SleepController
    participant S as SleepService
    participant DB as MySQL
    App->>API: PUT /api/sleep/{id} with JWT, date and hours
    Note over API,DB: Authentication checks token and active session before the action
    API->>S: UpdateAsync(owner, id, request)
    S->>DB: Lock owner and check the total excluding the old entry
    DB-->>S: Existing records for the target date
    S-->>API: Updated record or no match
    alt One row updated
        API-->>App: 200 and updated entry
        App->>App: Refresh history and Home
    else Daily limit exceeded
        API-->>App: 400 and remaining hours
    else No matching row
        API-->>App: 404
    end
```

```text
START API
    Read launch profile
    IF local Android profile and test DB is absent
        Use temporary accounts and in-memory sessions
    ELSE use the configured user store and session store
    Register authentication → authorization → controller routes

OPEN APP
    IF a saved token exists → open Home and verify with GET /api/auth/me
    ELSE submit account and password to POST /api/account/login
        Verify stored password hash
        IF invalid → show login error
        ELSE register session → return JWT → store encrypted token → open Home

LOAD HOME
    Verify identity and active session before displaying protected data
    Fetch the saved profile and daily summary using the device time offset
    IF database unavailable → display unavailable state
    ELSE bind the saved totals and goals to the three cards

OPEN HISTORY
    Choose a category and group its records by date
    IF Log record is selected on Home → submit supplied values together
    IF an entry is selected → open its category editor
        Validate fields → PUT the selected ID and changed category values
        Check JWT, owner, category and row → update one matching row
        IF successful → refresh history and Home
        ELSE show error or return to login if session expired

SIGN OUT
    POST /api/auth/logout → remove this session ID → clear local token → reset task
    IF server unreachable → offer device-only sign-out and explain the remaining risk
```

| Action | Request after `/api/` | Result |
|---|---|---|
| Login | `POST account/login` or `POST auth/login` | 200 and signed token |
| Inspect account or test role | `GET auth/me` or `GET auth/admin` | Claims or admin result |
| Read a list | `GET sleep`, `GET exercise`, `GET meals` | Signed-in user’s records |
| Read one item | `GET sleep/{id}`, `GET exercise/{id}`, `GET meals/{id}` | One owned entry |
| Save an edit | `PUT sleep/{id}`, `PUT exercise/{id}`, `PUT meals/{id}` | 200 for sleep and exercise, 204 for a meal |
| Sign out | `POST auth/logout` | 204 and revoked session |

**Common failures** · 400 invalid input · 401 login or session rejected · 403 valid session without permission · 404 no matching owned row · 503 no database configured for that operation.

## Directory map

```text
Moblie-CA-Pioneer6/
├── .vscode/                         Start the API and forward a device port
├── frontend/AndroidApp/             Open this folder in Android Studio
│   ├── gradle/                      Wrapper and version catalogue
│   └── app/src/
│       ├── main/java/com/example/androidapp/
│       │   ├── Login/               Account request
│       │   ├── api/                 Retrofit client, read and update calls
│       │   ├── dashboard/           Home, sheets, cards and view state
│       │   ├── jwt/                 Bearer calls and encrypted storage
│       │   ├── model/               Request and response data
│       │   └── repository/          History and update logic
│       ├── main/res/                XML views, navigation, theme and assets
│       ├── debug/                   Local network override
│       └── test/ and androidTest/   JVM and device checks
├── backend/
│   ├── AndroidBackend/              .NET solution
│   │   ├── AndroidBackend/          Program.cs and web project
│   │   │   ├── Controllers/         HTTP entry points
│   │   │   ├── Services/            Authentication and changes
│   │   │   ├── Security/            JWT validation and sessions
│   │   │   ├── DTOs/ and Models/    API contracts and stored entities
│   │   │   ├── Data/ and Migrations/  EF Core model and schema history
│   │   │   └── Views/ and wwwroot/  MVC starter website
│   │   └── database/                Separate session table script
│   └── AIService/                   Chat and goal review
├── tests/                           Standalone API checks
└── *.md                             Overview, run guides and handover
```

## File guide

[Android](#android) · [Backend](#backend) · [Database](#database) · [Tests](#tests) · [AI](#ai-features) · [Supporting files](#supporting-files) · [Assets](#assets-and-generated-files)

Select a filename to open its source. File names are relative to each linked directory.

## Android

### Account and protected requests

Folder · [frontend/AndroidApp/app/src/main/java/com/example/androidapp](frontend/AndroidApp/app/src/main/java/com/example/androidapp)

| File | Pseudocode or purpose |
|---|---|
| [LoginActivity.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) | Bind the form → read the stored token → open Main if present. Otherwise validate → performLogin → require success and a token → save it → clear password → open Main. |
| [Login/LoginRepository.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/Login/LoginRepository.kt) | Use the shared Retrofit client to create LoginApiService → forward login(request). |
| [Login/LoginApiService.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/Login/LoginApiService.kt) | Send account credentials to POST api/account/login → decode LoginResponse. |
| [model/LoginRequest.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/LoginRequest.kt) | Carry accountNumber and password to the login endpoint. |
| [model/LoginResponse.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/LoginResponse.kt) | Read success, message, userId, accountNumber and the optional token. |
| [api/RetrofitClient.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/RetrofitClient.kt) | Build Retrofit with BuildConfig.API_URL, Gson and OkHttp → disable redirects → allow 95 seconds for chat replies and 15 seconds for other calls. |
| [jwt/TokenStorage.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/TokenStorage.kt) | Load or create an Android Keystore key → encrypt token with AES-GCM → store ciphertext and IV in private preferences. Decrypt on read or clear unreadable data. |
| [jwt/ApiService.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/ApiService.kt) | Bind me, admin and logout. authorizedCall skips an absent token, attaches Bearer once, clears only the matching session on 401 and keeps a valid session on 403. |
| [jwt/Models.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/Models.kt) | Decode Profile(profileId, username, role, expiresAt) and AdminResult(message). |
| [AccountActivity.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/AccountActivity.kt) | loadProfile → show verified claims. checkAdmin → show permission result. logout → revoke and clear session → returnToLogin. Offer local sign-out when server confirmation fails. |

### Home and records

Folder · [frontend/AndroidApp/app/src/main/java/com/example/androidapp](frontend/AndroidApp/app/src/main/java/com/example/androidapp)

| File | Pseudocode or purpose |
|---|---|
| [MainActivity.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/MainActivity.kt) | Apply system insets → attach bottom navigation to the NavHost → scroll to top on Home reselection. |
| [dashboard/DashboardFragment.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) | Read the signed-in profile and today’s summary. Open history for the chosen category. |
| [dashboard/DashboardViewModel.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardViewModel.kt) | Keep the dashboard and unsaved profile draft in SavedStateHandle. |
| [dashboard/DashboardData.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardData.kt) | Define profile, daily totals and metrics → derive BMI → format values. Default goals are 8 hours, 30 minutes and 2,000 kcal. |
| [dashboard/DashboardCards.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardCards.kt) | bindProfile displays the greeting and missing measurements. bindMetric displays totals, units and goal progress with the ring capped at 100%. |
| [dashboard/DashboardSheetFragments.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) | Open Profile with editing disabled until data is ready. The save runs in a ViewModel so it can finish across rotation. |
| [dashboard/DashboardSheets.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheets.kt) | Bind the draft and validate the six profile fields. |
| [api/WellnessApiService.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/WellnessApiService.kt) | Read the daily summary and meals. Sleep and exercise have separate API interfaces. |
| [repository/WellnessRepository.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/WellnessRepository.kt) | Run the selected GET through authorizedCall → return the typed list or report an expired session, HTTP error or missing body. |
| [model/WellnessRecord.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/WellnessRecord.kt) | Decode ID, profile ID, date, optional sleep hours, exercise fields, notes and deletion state. |
| [model/Meal.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/Meal.kt) | Decode meal ID, profile ID, date, name and calories. |
| [RecordsFragment.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/records/RecordsFragment.kt) | Open the editor for the selected category and reload after changes. |
| [model/UpdateRecordDto.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/UpdateRecordDto.kt) | Send the sleep date, duration and optional notes. |
| [UpdateResult.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/UpdateResult.kt) | Map write responses to screen states, including sign-in and validation failures. |
| [LogRecordFragment.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/LogRecordFragment.kt) | Submit a single Home entry and keep the inputs if validation fails. |

### Screens and navigation

Folder · [frontend/AndroidApp/app/src/main](frontend/AndroidApp/app/src/main)

| File | Pseudocode or purpose |
|---|---|
| [AndroidManifest.xml](frontend/AndroidApp/app/src/main/AndroidManifest.xml) | Declare the launcher, MainActivity, AccountActivity and the photo provider. |
| [res/navigation/dashboard_graph.xml](frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml) | Connect Home, Records, AI, goal review, Profile and the record dialogs. |
| [res/menu/dashboard_navigation.xml](frontend/AndroidApp/app/src/main/res/menu/dashboard_navigation.xml) | Map Home, Records, AI and Information to destinations. |
| [res/layout/activity_login.xml](frontend/AndroidApp/app/src/main/res/layout/activity_login.xml) | Account and password inputs, show button, progress and error views → route keyboard Done to login. Password view state is disabled. |
| [res/layout/activity_main.xml](frontend/AndroidApp/app/src/main/res/layout/activity_main.xml) | Host the navigation graph and bottom tabs. |
| [res/layout/fragment_dashboard.xml](frontend/AndroidApp/app/src/main/res/layout/fragment_dashboard.xml) | Show the profile, today’s totals, Refresh and Log record. |
| [res/layout/card_profile.xml](frontend/AndroidApp/app/src/main/res/layout/card_profile.xml) | Show name, BMI, measurements, avatar and edit affordance. |
| [res/layout/card_metric.xml](frontend/AndroidApp/app/src/main/res/layout/card_metric.xml) | Reuse the metric layout for each goal. Bind each ring independently to avoid restoring one card's progress onto another. |
| [fragment_records.xml](frontend/AndroidApp/app/src/main/res/layout/fragment_records.xml) | Show the category tabs and saved entries. |
| [row_record.xml](frontend/AndroidApp/app/src/main/res/layout/row_record.xml) | Display the entry label, details and measurement. |
| [res/layout/sheet_editor.xml](frontend/AndroidApp/app/src/main/res/layout/sheet_editor.xml) | Provide fields shared by Profile and Log record. |
| [dialog_meal_form.xml](frontend/AndroidApp/app/src/main/res/layout/dialog_meal_form.xml) | Add or edit a meal, with an optional name and photo. |
| [res/layout/activity_account.xml](frontend/AndroidApp/app/src/main/res/layout/activity_account.xml) | Display account details, session checks, admin test and logout. |

## Backend

### Startup and authentication

Folder · [backend/AndroidBackend/AndroidBackend](backend/AndroidBackend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [Program.cs](backend/AndroidBackend/AndroidBackend/Program.cs) | Select local or configured host → choose accounts, session store and signing key → register EF, services and HTTP clients → optionally seed users and exit → authenticate → authorize → map controllers. |
| [Properties/launchSettings.json](backend/AndroidBackend/AndroidBackend/Properties/launchSettings.json) | Android profile selects Development and port 5288. Existing http and https profiles remain available separately. |
| [appsettings.json](backend/AndroidBackend/AndroidBackend/appsettings.json) | Read the empty Wellness connection setting, AI service URL, allowed hosts and logging defaults. |
| [appsettings.Development.json](backend/AndroidBackend/AndroidBackend/appsettings.Development.json) | Apply development logging levels. |
| [Controllers/LoginController.cs](backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) | Login accepts accountNumber or username → check configuration → call LoginAsync → return 200, 400, 401 or 503. Logout revokes the current session. |
| [DTOs/AuthDtos.cs](backend/AndroidBackend/AndroidBackend/DTOs/AuthDtos.cs) | Define the login request, login response and registration fields. |
| [Services/AuthService.cs](backend/AndroidBackend/AndroidBackend/Services/AuthService.cs) | Trim and uppercase the account number → find the user → verify PasswordHash → select server role → issue JWT. Only the in-memory admin receives ADMIN. |
| [Services/DemoAccounts.cs](backend/AndroidBackend/AndroidBackend/Services/DemoAccounts.cs) | Generate temporary accounts for development. Explicit seed mode requires an empty development user table and inserts two hashed test users. |
| [Services/JwtService.cs](backend/AndroidBackend/AndroidBackend/Services/JwtService.cs) | GenerateToken → assign owner, role, unique session ID and expiry → sign HS256 token → register session → return token. Logout removes the current ID. |
| [Security/JwtAuthenticationFilter.cs](backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs) | Configure signature, issuer, audience and lifetime checks → validate claims and active owner/session → protect endpoints by default. ProfileId reads the verified claim. |
| [Security/IJwtSessions.cs](backend/AndroidBackend/AndroidBackend/Security/IJwtSessions.cs) | Define Add, IsActive and Remove for the two session stores. |
| [Security/MemorySessions.cs](backend/AndroidBackend/AndroidBackend/Security/MemorySessions.cs) | Cache session ID and owner until expiry → match owner during validation → evict on logout. |
| [Security/MySqlJwtSessions.cs](backend/AndroidBackend/AndroidBackend/Security/MySqlJwtSessions.cs) | Use parameterised SQL → insert session and prune expired rows → check ID, owner and UTC expiry → delete revoked session. |
| [Controllers/JwtController.cs](backend/AndroidBackend/AndroidBackend/Controllers/JwtController.cs) | Me returns the verified profile, username, role and expiry. Admin requires the ADMIN role. |

### Reads and edits

Folder · [backend/AndroidBackend/AndroidBackend](backend/AndroidBackend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [LogRecordController.cs](backend/AndroidBackend/AndroidBackend/Controllers/LogRecordController.cs) | Submit one or more measurements in a single request. |
| [Controllers/MealsController.cs](backend/AndroidBackend/AndroidBackend/Controllers/MealsController.cs) | GetMeals filters by owner and sorts by date. GetMeal returns one owned meal or 404. |
| [DTOs/SleepRecordDto.cs](backend/AndroidBackend/AndroidBackend/DTOs/SleepRecordDto.cs) | Return ID, owner, date, sleep hours, notes and deletion state. |
| [DTOs/ExerciseRecordDto.cs](backend/AndroidBackend/AndroidBackend/DTOs/ExerciseRecordDto.cs) | Return ID, owner, date, activity, exercise minutes, notes and deletion state. |
| [DTOs/MealDto.cs](backend/AndroidBackend/AndroidBackend/DTOs/MealDto.cs) | Return ID, owner, date, name and calories. |
| [DTOs/UpdateRequests.cs](backend/AndroidBackend/AndroidBackend/DTOs/UpdateRequests.cs) | Use the meal request fields and an optional remove-photo flag. |
| [Controllers/UpdateController.cs](backend/AndroidBackend/AndroidBackend/Controllers/UpdateController.cs) | Update an existing meal by ID for the current user. |
| [Services/UpdateService.cs](backend/AndroidBackend/AndroidBackend/Services/UpdateService.cs) | Change meal data or remove a photo after matching the owner and row ID. |

## Database

**Existing databases** · Read the [upgrade warning](BACKEND.md#existing-databases) before running migrations. The current app reads sleep, exercise and nutrition from separate tables.

```text
users.UserId  ─┬─< sleep_records.ProfileId
               ├─< exercise_records.ProfileId
               ├─< meal_records.ProfileId
               ├── user_profiles.UserId
               └─< recommendations.UserId
JWT profileId ───< jwt_sessions.profile_id   logical owner reference
```

### Stored entities

Folder · [backend/AndroidBackend/AndroidBackend](backend/AndroidBackend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [Data/WellnessDbContext.cs](backend/AndroidBackend/AndroidBackend/Data/WellnessDbContext.cs) | Map account, profile, measurement and suggestion tables. Lock the user row before checking daily limits. |
| [Models/User.cs](backend/AndroidBackend/AndroidBackend/Models/User.cs) | Map users with UserId, AccountNumber, PasswordHash and timestamps. |
| [ExerciseRecord.cs](backend/AndroidBackend/AndroidBackend/Models/ExerciseRecord.cs) | One exercise activity, date and duration per row. |
| [SleepRecord.cs](backend/AndroidBackend/AndroidBackend/Models/SleepRecord.cs) | One sleep entry per row, with an optional note. |
| [Models/Meal.cs](backend/AndroidBackend/AndroidBackend/Models/Meal.cs) | Map Meals with owner, date, name and calories. There is no Deleted flag. |

### Schema setup

Folder · [backend/AndroidBackend](backend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [database/jwt.sql](backend/AndroidBackend/database/jwt.sql) | Create jwt_sessions keyed by jti with profile_id and indexed expires_utc. Run separately from EF. |
| [.config/dotnet-tools.json](backend/AndroidBackend/.config/dotnet-tools.json) | Pin the EF command-line tool used for migrations. |

### Migration history in order

Folder · [backend/AndroidBackend/AndroidBackend/Migrations](backend/AndroidBackend/AndroidBackend/Migrations)

| File | Pseudocode or purpose |
|---|---|
| [20261223085437_InitialCreate.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223085437_InitialCreate.cs) | Create users with an auto-generated ID, unique account, password hash and timestamps. |
| [20261223090852_UpdateUserSchema.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223090852_UpdateUserSchema.cs) | Rename Id to UserId and PasswordHash to Password without changing stored values. |
| [20261223091633_passwordHash.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223091633_passwordHash.cs) | Preserve the historical migration. Up and Down are empty. |
| [20261223092243_LoginRequestAdjustment.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223092243_LoginRequestAdjustment.cs) | Rename Password back to PasswordHash. |
| [20261223140430_IntegrateWellnessRecords.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223140430_IntegrateWellnessRecords.cs) | Restore automatic UserId numbering → add Meals and Records with indexed owner relationships. |
| [Later migrations](backend/AndroidBackend/AndroidBackend/Migrations) | Create separate measurement, goal and recommendation tables. RemoveLegacyRecords drops the old combined table. |
| [WellnessDbContextModelSnapshot.cs](backend/AndroidBackend/AndroidBackend/Migrations/WellnessDbContextModelSnapshot.cs) | Describe the latest EF model for comparison when adding the next migration. |

## Tests

### API tests

| File in the project root | Pseudocode or purpose |
|---|---|
| [tests/check_jwt.py](tests/check_jwt.py) | Build Release → start isolated hosts → test credentials, roles, missing storage, two users and devices, revocation and expiry → stop test processes. |
| [check_daily_summary.py](tests/check_daily_summary.py) | Check daily aggregation, account isolation and competing exercise saves. |
| [check_sleep.py](tests/check_sleep.py) | Check daily sleep limits, notes and rollback. |

### Android unit tests

Folder · [frontend/AndroidApp/app/src/test/java/com/example/androidapp](frontend/AndroidApp/app/src/test/java/com/example/androidapp)

| File | Pseudocode or purpose |
|---|---|
| [ExampleUnitTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/ExampleUnitTest.kt) | Run the template arithmetic assertion. |
| [jwt/AuthorizedCallTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/jwt/AuthorizedCallTest.kt) | Verify missing token, single Bearer prefix, 401, 403 and a late 401 arriving after a new login. |
| [WellnessRepositoryTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/WellnessRepositoryTest.kt) | Use MockWebServer to check GET routes, headers, IDs and unavailable storage versus an expired session. |
| [MealRepositoryTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/MealRepositoryTest.kt) | Check meal requests and session expiry during photo retrieval. |

### Android device tests

Folder · [frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp](frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp)

| File | Pseudocode or purpose |
|---|---|
| [DashboardTest.kt](frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp/DashboardTest.kt) | On a signed-in test device check profile loading, rotation, navigation and validation. |
| [ExampleInstrumentedTest.kt](frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp/ExampleInstrumentedTest.kt) | Confirm installed package identity. |

## AI features

### Chat and goal review

Folder · [backend/AIService](backend/AIService)

| File | Pseudocode or purpose |
|---|---|
| [main.py](backend/AIService/main.py) | Register [chat](backend/AIService/routers/chat_router.py) and [agent steps](backend/AIService/routers/agent_router.py). Both use [OpenRouter](backend/AIService/services/openrouter.py). |
| [requirements.txt](backend/AIService/requirements.txt) | Pin the FastAPI and OpenAI SDK dependencies. |
| [.gitignore](backend/AIService/.gitignore) | Keep Python environment and cache files out of version control. |

### Chat and record APIs

Folder · [backend/AndroidBackend/AndroidBackend](backend/AndroidBackend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [Controllers/ChatController.cs](backend/AndroidBackend/AndroidBackend/Controllers/ChatController.cs) | Require JWT for POST /api/chat and return a reply and request ID. |
| [Services/ChatService.cs](backend/AndroidBackend/AndroidBackend/Services/ChatService.cs) | Read owner-scoped records, aggregate daily values and call the loopback AI service. |
| [Services/PromptService.cs](backend/AndroidBackend/AndroidBackend/Services/PromptService.cs) | Combine goals, measured totals and weekly statistics with instructions. |
| [DTOs/ChatDtos.cs](backend/AndroidBackend/AndroidBackend/DTOs/ChatDtos.cs) | Validate goals, message, time offset and recent conversation turns. |
| [Prompts/WellnessChat.txt](backend/AndroidBackend/AndroidBackend/Prompts/WellnessChat.txt) | Guide wellness replies and handling of missing data. |
| [Controllers/DashboardController.cs](backend/AndroidBackend/AndroidBackend/Controllers/DashboardController.cs) | Read today's saved totals for the signed-in user. |
| [Services/DailySummaryService.cs](backend/AndroidBackend/AndroidBackend/Services/DailySummaryService.cs) | Aggregate daily totals for Home, Chat and goal review. |
| [Controllers/ProfileController.cs](backend/AndroidBackend/AndroidBackend/Controllers/ProfileController.cs) | Read and update the current user's profile. |
| [Services/ProfileService.cs](backend/AndroidBackend/AndroidBackend/Services/ProfileService.cs) | Save measurements and goals in `user_profiles`. |
| [AgentController.cs](backend/AndroidBackend/AndroidBackend/Controllers/AgentController.cs) | Return a review and accept one decision for each proposal. |
| [AgentService.cs](backend/AndroidBackend/AndroidBackend/Services/AgentService.cs) | Check user records and propose a habit for approval. |
| [Controllers/SleepController.cs](backend/AndroidBackend/AndroidBackend/Controllers/SleepController.cs) | Handles category-specific records for the signed-in user. |
| [Services/SleepService.cs](backend/AndroidBackend/AndroidBackend/Services/SleepService.cs) | Checks the daily sleep limit and reads saved sleep. |
| [Controllers/ExerciseController.cs](backend/AndroidBackend/AndroidBackend/Controllers/ExerciseController.cs) | Read, add, edit and delete activities. Check the total before committing a change. |
| [Services/ExerciseService.cs](backend/AndroidBackend/AndroidBackend/Services/ExerciseService.cs) | Checks the daily exercise limit and reads saved exercise. |
| [Services/NutritionService.cs](backend/AndroidBackend/AndroidBackend/Services/NutritionService.cs) | Read, create and remove meals, including optional photos. |
| [DTOs/WellnessDtos.cs](backend/AndroidBackend/AndroidBackend/DTOs/WellnessDtos.cs) | Define the profile values and daily goals returned to Android. |

## Supporting files

### Team and tooling

| File in the project root | Pseudocode or purpose |
|---|---|
| [README.md](README.md) | Start the app and choose the correct development mode. |
| [OVERVIEW.md](OVERVIEW.md) | Trace a feature from the UI to stored data and find a file. |
| [FRONTEND.md](FRONTEND.md) | Set up a device and follow the XML, View Binding and test conventions. |
| [BACKEND.md](BACKEND.md) | Configure MySQL, inspect payloads and run API checks. |
| [CA_CHECKLIST.md](CA_CHECKLIST.md) | Track the eight CA features, developer tasks, demo checks and submission. |
| [INTEGRATION_HANDOVER.md](INTEGRATION_HANDOVER.md) | Historical notes from the first integration. Follow the current run guides for setup. |
| [.vscode/tasks.json](.vscode/tasks.json) | Run Android backend starts dotnet. Connect Android device forwards port 5288 on one device. |
| [.gitignore](.gitignore) | Exclude credentials, local SDK paths, generated output and other machine-specific files. |

### Solution and dependencies

Folder · [backend/AndroidBackend](backend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [AndroidBackend.slnx](backend/AndroidBackend/AndroidBackend.slnx) | Open the .NET solution and load its web project. |
| [AndroidBackend/AndroidBackend.csproj](backend/AndroidBackend/AndroidBackend/AndroidBackend.csproj) | Build the .NET 10 web application with EF Core, the MySQL provider and imported packages. |
| [JwtPackages.props](backend/AndroidBackend/JwtPackages.props) | Share JWT, MySQL connector and related dependencies with the web project. |

### Android build

Folder · [frontend/AndroidApp](frontend/AndroidApp)

| File | Pseudocode or purpose |
|---|---|
| [settings.gradle.kts](frontend/AndroidApp/settings.gradle.kts) | Resolve plugins and libraries from the configured repositories → include the app module. |
| [build.gradle.kts](frontend/AndroidApp/build.gradle.kts) | Declare the Android application plugin for module use. |
| [app/build.gradle.kts](frontend/AndroidApp/app/build.gradle.kts) | Enable View Binding, select minimum API 30 and target API 37 and build variant URL. Redirect OneDrive build output on Windows. |
| [gradle.properties](frontend/AndroidApp/gradle.properties) | Set Gradle JVM options, configuration cache and Kotlin style. |
| [gradle/libs.versions.toml](frontend/AndroidApp/gradle/libs.versions.toml) | Map plugin and dependency aliases to pinned versions. |
| [gradle/wrapper/gradle-wrapper.properties](frontend/AndroidApp/gradle/wrapper/gradle-wrapper.properties) | Select the Gradle distribution for the wrapper. |
| [gradle/wrapper/gradle-wrapper.jar](frontend/AndroidApp/gradle/wrapper/gradle-wrapper.jar) | Run the wrapper bootstrap using the selected distribution. |
| [gradlew](frontend/AndroidApp/gradlew) | Unix entry script for Gradle tasks. |
| [gradlew.bat](frontend/AndroidApp/gradlew.bat) | Windows entry script for Gradle tasks. |
| [.gitignore](frontend/AndroidApp/.gitignore) | Skip local project configuration and build output. |
| [app/.gitignore](frontend/AndroidApp/app/.gitignore) | Skip the app module build directory. |
| [app/src/main/keepRules/rules.keep](frontend/AndroidApp/app/src/main/keepRules/rules.keep) | Template for future R8 keep rules. No active custom rules. |
| [app/src/debug/res/xml/jwt_network_security.xml](frontend/AndroidApp/app/src/debug/res/xml/jwt_network_security.xml) | Permit local debug HTTP only for 127.0.0.1 and 10.0.2.2. |

### Android resources and policy

Folder · [frontend/AndroidApp/app/src/main/res](frontend/AndroidApp/app/src/main/res)

| File | Pseudocode or purpose |
|---|---|
| [xml/jwt_network_security.xml](frontend/AndroidApp/app/src/main/res/xml/jwt_network_security.xml) | Deny cleartext network traffic in the main configuration. |
| [xml/backup_rules.xml](frontend/AndroidApp/app/src/main/res/xml/backup_rules.xml) | Exclude current and legacy session preferences from older backup flows. |
| [xml/data_extraction_rules.xml](frontend/AndroidApp/app/src/main/res/xml/data_extraction_rules.xml) | Exclude session preferences from cloud backup and device transfer. |
| [color/nav_item.xml](frontend/AndroidApp/app/src/main/res/color/nav_item.xml) | Select a navigation item tint based on its checked state. |
| [values/colors.xml](frontend/AndroidApp/app/src/main/res/values/colors.xml) | Define shared blue, surface, text and status colours. |
| [values/themes.xml](frontend/AndroidApp/app/src/main/res/values/themes.xml) | Apply the light Material theme and shared palette. |
| [values/jwt_themes.xml](frontend/AndroidApp/app/src/main/res/values/jwt_themes.xml) | Provide typography and styles for account and authentication UI. |
| [values/styles.xml](frontend/AndroidApp/app/src/main/res/values/styles.xml) | Reuse dashboard and form styles. |
| [values/strings.xml](frontend/AndroidApp/app/src/main/res/values/strings.xml) | Supply navigation, dashboard and shared display strings. |
| [values/auth_strings.xml](frontend/AndroidApp/app/src/main/res/values/auth_strings.xml) | Supply login, connection, role and logout labels and errors. |
| [values/record_strings.xml](frontend/AndroidApp/app/src/main/res/values/record_strings.xml) | Supply record and edit field labels and validation messages. |
| [values/dimens.xml](frontend/AndroidApp/app/src/main/res/values/dimens.xml) | Set default layout dimensions, spacing and sizes. |
| [values-w360dp-h790dp/dimens.xml](frontend/AndroidApp/app/src/main/res/values-w360dp-h790dp/dimens.xml) | Override sizing when available width and height meet both thresholds. |

### MVC website

Folder · [backend/AndroidBackend/AndroidBackend](backend/AndroidBackend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [Controllers/HomeController.cs](backend/AndroidBackend/AndroidBackend/Controllers/HomeController.cs) | Serve the starter Home, Privacy and Error pages independently of Android. |
| [Models/ErrorViewModel.cs](backend/AndroidBackend/AndroidBackend/Models/ErrorViewModel.cs) | Carry the request ID and determine whether to show it. |
| [Views/Home/Index.cshtml](backend/AndroidBackend/AndroidBackend/Views/Home/Index.cshtml) | Render the starter home page. |
| [Views/Home/Privacy.cshtml](backend/AndroidBackend/AndroidBackend/Views/Home/Privacy.cshtml) | Render the privacy template. |
| [Views/Shared/Error.cshtml](backend/AndroidBackend/AndroidBackend/Views/Shared/Error.cshtml) | Display error details and an optional request ID. |
| [Views/Shared/_Layout.cshtml](backend/AndroidBackend/AndroidBackend/Views/Shared/_Layout.cshtml) | Assemble shared navigation and assets around the selected page body. |
| [Views/Shared/_Layout.cshtml.css](backend/AndroidBackend/AndroidBackend/Views/Shared/_Layout.cshtml.css) | Style shared layout elements. |
| [Views/Shared/_ValidationScriptsPartial.cshtml](backend/AndroidBackend/AndroidBackend/Views/Shared/_ValidationScriptsPartial.cshtml) | Include client-side form validation scripts when requested. |
| [Views/_ViewImports.cshtml](backend/AndroidBackend/AndroidBackend/Views/_ViewImports.cshtml) | Make MVC namespaces and tag helpers available to Razor. |
| [Views/_ViewStart.cshtml](backend/AndroidBackend/AndroidBackend/Views/_ViewStart.cshtml) | Choose the shared layout for views. |
| [wwwroot/css/site.css](backend/AndroidBackend/AndroidBackend/wwwroot/css/site.css) | Apply starter website styles. |
| [wwwroot/favicon.ico](backend/AndroidBackend/AndroidBackend/wwwroot/favicon.ico) | Supply the browser tab icon. |
| [wwwroot/js/site.js](backend/AndroidBackend/AndroidBackend/wwwroot/js/site.js) | Template script with no application logic. |

## Assets and generated files

Expand a group or search the Markdown source for a filename. Each entry links to the tracked file. Generated descriptors and third-party libraries are listed for reference.

<details>
<summary>EF descriptors · 6 files</summary>

### EF descriptors

Folder · [backend/AndroidBackend/AndroidBackend/Migrations](backend/AndroidBackend/AndroidBackend/Migrations)

| File | Pseudocode or purpose |
|---|---|
| [.gitkeep](backend/AndroidBackend/AndroidBackend/Migrations/.gitkeep) | Keep the migration folder in Git. |
| [20261223085437_InitialCreate.Designer.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223085437_InitialCreate.Designer.cs) | Describe the EF target model after InitialCreate. |
| [20261223090852_UpdateUserSchema.Designer.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223090852_UpdateUserSchema.Designer.cs) | Describe the EF target model after UpdateUserSchema. |
| [20261223091633_passwordHash.Designer.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223091633_passwordHash.Designer.cs) | Describe the EF target model after passwordHash. |
| [20261223092243_LoginRequestAdjustment.Designer.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223092243_LoginRequestAdjustment.Designer.cs) | Describe the EF target model after LoginRequestAdjustment. |
| [20261223140430_IntegrateWellnessRecords.Designer.cs](backend/AndroidBackend/AndroidBackend/Migrations/20261223140430_IntegrateWellnessRecords.Designer.cs) | Describe the EF target model after IntegrateWellnessRecords. |

</details>

<details>
<summary>Android artwork · 27 files</summary>

### Android artwork

Folder · [frontend/AndroidApp/app/src/main/res](frontend/AndroidApp/app/src/main/res)

| File | Pseudocode or purpose |
|---|---|
| [drawable/circle.xml](frontend/AndroidApp/app/src/main/res/drawable/circle.xml) | Circular background for card icons. |
| [drawable/ic_edit.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_edit.xml) | Edit pencil on a profile or history row. |
| [drawable/ic_exercise.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_exercise.xml) | Exercise category symbol. |
| [drawable/ic_home.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_home.xml) | Home tab icon. |
| [drawable/ic_launcher_background.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_launcher_background.xml) | Background layer of the launcher icon. |
| [drawable/ic_launcher_foreground.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_launcher_foreground.xml) | Foreground layer of the launcher icon. |
| [drawable/ic_nutrition.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_nutrition.xml) | Nutrition symbol. |
| [drawable/ic_plus.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_plus.xml) | Add record icon. |
| [drawable/ic_profile.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_profile.xml) | Profile tab icon. |
| [drawable/ic_records.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_records.xml) | Records tab icon. |
| [drawable/ic_sleep.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_sleep.xml) | Sleep category symbol. |
| [drawable/jwt_ic_wellness.xml](frontend/AndroidApp/app/src/main/res/drawable/jwt_ic_wellness.xml) | Wellness logo. |
| [drawable/jwt_session_panel.xml](frontend/AndroidApp/app/src/main/res/drawable/jwt_session_panel.xml) | Background of the session panel. |
| [drawable/profile_avatar.xml](frontend/AndroidApp/app/src/main/res/drawable/profile_avatar.xml) | Profile avatar. |
| [drawable/profile_background.xml](frontend/AndroidApp/app/src/main/res/drawable/profile_background.xml) | Background of the profile card. |
| [mipmap-anydpi/ic_launcher.xml](frontend/AndroidApp/app/src/main/res/mipmap-anydpi/ic_launcher.xml) | Adaptive standard launcher icon. |
| [mipmap-anydpi/ic_launcher_round.xml](frontend/AndroidApp/app/src/main/res/mipmap-anydpi/ic_launcher_round.xml) | Adaptive round launcher icon. |
| [mipmap-hdpi/ic_launcher.webp](frontend/AndroidApp/app/src/main/res/mipmap-hdpi/ic_launcher.webp) | Density-specific standard launcher icon. |
| [mipmap-hdpi/ic_launcher_round.webp](frontend/AndroidApp/app/src/main/res/mipmap-hdpi/ic_launcher_round.webp) | Density-specific round launcher icon. |
| [mipmap-mdpi/ic_launcher.webp](frontend/AndroidApp/app/src/main/res/mipmap-mdpi/ic_launcher.webp) | Density-specific standard launcher icon. |
| [mipmap-mdpi/ic_launcher_round.webp](frontend/AndroidApp/app/src/main/res/mipmap-mdpi/ic_launcher_round.webp) | Density-specific round launcher icon. |
| [mipmap-xhdpi/ic_launcher.webp](frontend/AndroidApp/app/src/main/res/mipmap-xhdpi/ic_launcher.webp) | Density-specific standard launcher icon. |
| [mipmap-xhdpi/ic_launcher_round.webp](frontend/AndroidApp/app/src/main/res/mipmap-xhdpi/ic_launcher_round.webp) | Density-specific round launcher icon. |
| [mipmap-xxhdpi/ic_launcher.webp](frontend/AndroidApp/app/src/main/res/mipmap-xxhdpi/ic_launcher.webp) | Density-specific standard launcher icon. |
| [mipmap-xxhdpi/ic_launcher_round.webp](frontend/AndroidApp/app/src/main/res/mipmap-xxhdpi/ic_launcher_round.webp) | Density-specific round launcher icon. |
| [mipmap-xxxhdpi/ic_launcher.webp](frontend/AndroidApp/app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp) | Density-specific standard launcher icon. |
| [mipmap-xxxhdpi/ic_launcher_round.webp](frontend/AndroidApp/app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp) | Density-specific round launcher icon. |

</details>

<details>
<summary>Bootstrap · 45 files</summary>

### Bootstrap

Folder · [backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap)

| File | Pseudocode or purpose |
|---|---|
| [LICENSE](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/LICENSE) | Redistribution terms for Bootstrap. |
| [dist/css/bootstrap-grid.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.css) | Style the MVC grid. |
| [dist/css/bootstrap-grid.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-grid.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.min.css) | Style the MVC grid. Minified distribution. |
| [dist/css/bootstrap-grid.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-grid.rtl.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.rtl.css) | Style the MVC grid in right-to-left layouts. |
| [dist/css/bootstrap-grid.rtl.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.rtl.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-grid.rtl.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.rtl.min.css) | Style the MVC grid in right-to-left layouts. Minified distribution. |
| [dist/css/bootstrap-grid.rtl.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-grid.rtl.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-reboot.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.css) | Style the MVC base elements. |
| [dist/css/bootstrap-reboot.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-reboot.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.min.css) | Style the MVC base elements. Minified distribution. |
| [dist/css/bootstrap-reboot.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-reboot.rtl.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.rtl.css) | Style the MVC base elements in right-to-left layouts. |
| [dist/css/bootstrap-reboot.rtl.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.rtl.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-reboot.rtl.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.rtl.min.css) | Style the MVC base elements in right-to-left layouts. Minified distribution. |
| [dist/css/bootstrap-reboot.rtl.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-reboot.rtl.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-utilities.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.css) | Style the MVC utility classes. |
| [dist/css/bootstrap-utilities.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-utilities.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.min.css) | Style the MVC utility classes. Minified distribution. |
| [dist/css/bootstrap-utilities.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-utilities.rtl.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.rtl.css) | Style the MVC utility classes in right-to-left layouts. |
| [dist/css/bootstrap-utilities.rtl.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.rtl.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap-utilities.rtl.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.rtl.min.css) | Style the MVC utility classes in right-to-left layouts. Minified distribution. |
| [dist/css/bootstrap-utilities.rtl.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap-utilities.rtl.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.css) | Style the MVC pages. |
| [dist/css/bootstrap.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.min.css) | Style the MVC pages. Minified distribution. |
| [dist/css/bootstrap.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap.rtl.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.rtl.css) | Style the MVC pages in right-to-left layouts. |
| [dist/css/bootstrap.rtl.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.rtl.css.map) | Map bundled source positions for browser debugging. |
| [dist/css/bootstrap.rtl.min.css](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.rtl.min.css) | Style the MVC pages in right-to-left layouts. Minified distribution. |
| [dist/css/bootstrap.rtl.min.css.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/css/bootstrap.rtl.min.css.map) | Map bundled source positions for browser debugging. |
| [dist/js/bootstrap.bundle.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.bundle.js) | Bootstrap interactions bundled with Popper. |
| [dist/js/bootstrap.bundle.js.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.bundle.js.map) | Map bundled source positions for browser debugging. |
| [dist/js/bootstrap.bundle.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.bundle.min.js) | Bootstrap interactions bundled with Popper. Minified distribution. |
| [dist/js/bootstrap.bundle.min.js.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.bundle.min.js.map) | Map bundled source positions for browser debugging. |
| [dist/js/bootstrap.esm.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.esm.js) | Bootstrap components for ES module import. |
| [dist/js/bootstrap.esm.js.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.esm.js.map) | Map bundled source positions for browser debugging. |
| [dist/js/bootstrap.esm.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.esm.min.js) | Bootstrap components for ES module import. Minified distribution. |
| [dist/js/bootstrap.esm.min.js.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.esm.min.js.map) | Map bundled source positions for browser debugging. |
| [dist/js/bootstrap.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.js) | Bootstrap interactive components. |
| [dist/js/bootstrap.js.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.js.map) | Map bundled source positions for browser debugging. |
| [dist/js/bootstrap.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.min.js) | Bootstrap interactive components. Minified distribution. |
| [dist/js/bootstrap.min.js.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/bootstrap/dist/js/bootstrap.min.js.map) | Map bundled source positions for browser debugging. |

</details>

<details>
<summary>jQuery · 7 files</summary>

### jQuery

Folder · [backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery)

| File | Pseudocode or purpose |
|---|---|
| [LICENSE.txt](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery/LICENSE.txt) | Redistribution terms for jQuery. |
| [dist/jquery.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery/dist/jquery.js) | DOM, events and browser utilities. |
| [dist/jquery.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery/dist/jquery.min.js) | DOM, events and browser utilities. Minified distribution. |
| [dist/jquery.min.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery/dist/jquery.min.map) | Map bundled source positions for browser debugging. |
| [dist/jquery.slim.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery/dist/jquery.slim.js) | Reduced browser DOM library. |
| [dist/jquery.slim.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery/dist/jquery.slim.min.js) | Reduced browser DOM library. Minified distribution. |
| [dist/jquery.slim.min.map](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery/dist/jquery.slim.min.map) | Map bundled source positions for browser debugging. |

</details>

<details>
<summary>jQuery Validation · 5 files</summary>

### jQuery Validation

Folder · [backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation)

| File | Pseudocode or purpose |
|---|---|
| [LICENSE.md](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation/LICENSE.md) | Redistribution terms for jQuery Validation. |
| [dist/additional-methods.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation/dist/additional-methods.js) | Provide extra form validation rules. |
| [dist/additional-methods.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation/dist/additional-methods.min.js) | Provide extra form validation rules. Minified distribution. |
| [dist/jquery.validate.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation/dist/jquery.validate.js) | Validate browser form fields. |
| [dist/jquery.validate.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation/dist/jquery.validate.min.js) | Validate browser form fields. Minified distribution. |

</details>

<details>
<summary>Unobtrusive validation · 3 files</summary>

### Unobtrusive validation

Folder · [backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation-unobtrusive](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation-unobtrusive)

| File | Pseudocode or purpose |
|---|---|
| [LICENSE.txt](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation-unobtrusive/LICENSE.txt) | Redistribution terms for Unobtrusive validation. |
| [dist/jquery.validate.unobtrusive.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation-unobtrusive/dist/jquery.validate.unobtrusive.js) | Convert HTML validation attributes to jQuery rules. |
| [dist/jquery.validate.unobtrusive.min.js](backend/AndroidBackend/AndroidBackend/wwwroot/lib/jquery-validation-unobtrusive/dist/jquery.validate.unobtrusive.min.js) | Convert HTML validation attributes to jQuery rules. Minified distribution. |

</details>
