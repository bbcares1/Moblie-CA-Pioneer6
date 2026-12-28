# Pioneer6 · Project overview

**Start here** · [CA checklist by developer](CA_CHECKLIST.md) · [Run locally](README.md#run-locally) · [My branch](INTEGRATION_HANDOVER.md#find-your-branch) · [Android guide](FRONTEND.md) · [API and MySQL](BACKEND.md)

## At a glance

The Android app signs in, loads the current user's wellness history and edits saved entries. One .NET process handles both authentication and records. **Home calculates today's totals on the phone.** Chat uses the current goals and seven days of saved totals. Daily previews stay on the phone. To change a saved record, open its history row and save the edit.

```text
Android Studio          VS Code or Visual Studio           MySQL
Kotlin and XML          ASP.NET Core 10                     Test schema
LoginActivity       →   LoginController → AuthService   →   users
TokenStorage        ←   JwtService                      →   jwt_sessions
DashboardFragment   →   RecordsController               →   Records
MealsFragment       →   MealsController                 →   Meals
UpdateActivity      →   UpdateController → UpdateService →  Records or Meals
AccountActivity     →   LoginController.Logout          →   revoke session
```

**Run order** · Start [the API](backend/AndroidBackend/AndroidBackend/Program.cs) with the Android profile → forward port 5288 → run [app](frontend/AndroidApp/app) in Android Studio. Use MySQL for history. With no database, temporary credentials allow sign-in and session checks.

| I want to change… | Start in Android | Follow it into .NET | Data |
|---|---|---|---|
| Login | [LoginActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/LoginActivity.kt) | [LoginController](backend/AndroidBackend/AndroidBackend/Controllers/LoginController.cs) → [AuthService](backend/AndroidBackend/AndroidBackend/Services/AuthService.cs) | `users` |
| JWT and logout | [AccountActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/AccountActivity.kt) → [authorizedCall](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt/ApiService.kt) | [JWT checks](backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs) → [JwtService](backend/AndroidBackend/AndroidBackend/Services/JwtService.cs) | `jwt_sessions` |
| Home, goals or profile | [DashboardFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) → [cards](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardCards.kt) | [Identity](backend/AndroidBackend/AndroidBackend/Controllers/JwtController.cs) and three GETs | Local profile and preview |
| Sleep or exercise | [History sheets](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) | [RecordsController](backend/AndroidBackend/AndroidBackend/Controllers/RecordsController.cs) | `Records` |
| Nutrition | [Meals sheet](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) | [MealsController](backend/AndroidBackend/AndroidBackend/Controllers/MealsController.cs) | `Meals` |
| Edit any category | [UpdateActivity](frontend/AndroidApp/app/src/main/java/com/example/androidapp/UpdateActivity.kt) → [UpdateRepository](frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/UpdateRepository.kt) | [UpdateController](backend/AndroidBackend/AndroidBackend/Controllers/UpdateController.cs) → [UpdateService](backend/AndroidBackend/AndroidBackend/Services/UpdateService.cs) | Existing ID and owner |
| Chatbot | [ChatFragment](frontend/AndroidApp/app/src/main/java/com/example/androidapp/chat/ChatFragment.kt) | [ChatController](backend/AndroidBackend/AndroidBackend/Controllers/ChatController.cs) → [FastAPI](backend/AIService/main.py) → Ollama | [Local setup](BACKEND.md#run-the-local-chatbot) |

**Still open** · Registration, creating and deleting records, persistent profile/goals and agent actions. A `Deleted` filter hides a flagged record. No DELETE endpoint exists.

[Main pseudocode](#main-pseudocode) · [Directory map](#directory-map) · [Android](#android) · [Backend](#backend) · [Database](#database) · [Tests](#tests) · [Scaffolds](#scaffolds) · [Supporting files](#supporting-files)

## Main pseudocode

**Example** · Editing sleep hours follows this path. Exercise and meals use the same editor with different request fields.

```mermaid
sequenceDiagram
    participant App as History and editor
    participant API as UpdateController
    participant S as UpdateService
    participant DB as MySQL
    App->>API: PUT /api/records/sleep/{id} with JWT, date and hours
    Note over API,DB: Authentication checks token and active session before the action
    API->>S: UpdateSleepAsync(id, owner, data)
    S->>DB: Update matching active sleep row for owner
    DB-->>S: Affected rows
    S-->>API: Row count
    alt One row updated
        API-->>App: 204
        App->>App: RESULT_OK and reload saved history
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
    Fetch sleep, exercise and meal lists with the bearer token
    IF database unavailable → display unavailable state
    ELSE sum today's hours, minutes and calories → bind three cards

OPEN HISTORY
    Choose category → filter and sort → group rows by date
    IF preview or profile → validate inputs → update local state only
    IF existing row selected → pass category, ID and fields to UpdateActivity
        Validate fields → PUT the selected ID and changed category values
        Check JWT, owner, category and row → update one matching row
        IF 204 → return RESULT_OK → refresh history and reload Home
        ELSE show error or return to login if session expired

SIGN OUT
    POST /api/auth/logout → remove this session ID → clear local token → reset task
    IF server unreachable → offer device-only sign-out and explain the remaining risk
```

| Action | Request after `/api/` | Result |
|---|---|---|
| Login | `POST account/login` or `POST auth/login` | 200 and signed token |
| Inspect account or test role | `GET auth/me` or `GET auth/admin` | Claims or admin result |
| Read a list | `GET records/sleep`, `GET records/exercise`, `GET meals` | Signed-in user's rows, newest first |
| Read one item | `GET records/{id}` or `GET meals/{id}` | One owned entity. Android edits from existing list data. |
| Save an edit | `PUT records/sleep/{id}`, `PUT records/exercise/{id}`, `PUT meals/{id}` | 204 and refresh |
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
│   └── AIService/                   Local chat service
├── tests/                           Standalone API checks
└── *.md                             Overview, run guides and handover
```

## File guide

[Android](#android) · [Backend](#backend) · [Database](#database) · [Tests](#tests) · [Scaffolds](#scaffolds) · [Supporting files](#supporting-files) · [Assets](#assets-and-generated-files)

**246 tracked files** · Select a filename to open its source. Arrows summarise control flow. For XML, settings and bundled assets, the description explains what consumes the file. File names are relative to each linked directory. The last sections group supporting files to keep the application paths easy to scan.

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
| [dashboard/DashboardFragment.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardFragment.kt) | Bind cards and observe state → loadToday on resume or refresh → verify identity → fetch lists → filter to local date → sum totals. Cancel superseded loads. |
| [dashboard/DashboardViewModel.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardViewModel.kt) | Keep DashboardState in SavedStateHandle. showAccount fills a blank name, showToday updates totals and status, save changes the local profile or preview. |
| [dashboard/DashboardData.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardData.kt) | Define profile, daily totals and metrics → derive BMI → format values. Default goals are 8 hours, 30 minutes and 2,000 kcal. |
| [dashboard/DashboardCards.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardCards.kt) | bindProfile displays the greeting and missing measurements. bindMetric displays totals, units and goal progress with the ring capped at 100%. |
| [dashboard/DashboardSheetFragments.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheetFragments.kt) | RecordsFragment and MealsFragment load lists → applyFilters → send selected ID and fields to UpdateActivity → reload on RESULT_OK. ProfileFragment and LogRecordFragment edit local state. |
| [dashboard/DashboardSheets.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/dashboard/DashboardSheets.kt) | bindRecordHistory and bindMealHistory group rows by day and display goals. bindEditor and readNumber validate profile, goal and preview values. |
| [api/WellnessApiService.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/WellnessApiService.kt) | Declare the three bearer-protected GET requests for sleep, exercise and meals. |
| [repository/WellnessRepository.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/WellnessRepository.kt) | Run the selected GET through authorizedCall → return the typed list or report an expired session, HTTP error or missing body. |
| [model/WellnessRecord.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/WellnessRecord.kt) | Decode ID, profile ID, date, optional sleep hours, exercise fields, notes and deletion state. |
| [model/Meal.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/Meal.kt) | Decode meal ID, profile ID, date, name and calories. |
| [UpdateActivity.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/UpdateActivity.kt) | Read extras → show category fields and date picker → validateAndUpdate → save → send RESULT_OK on success. Retain form on recoverable error. |
| [model/UpdateRecordDto.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/model/UpdateRecordDto.kt) | Select Sleep(date, sleepHours), Exercise(date, activity, exerciseMinutes) or Meal(date, name, calories). |
| [repository/UpdateRepository.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/repository/UpdateRepository.kt) | Reject invalid ID → choose PUT from the request type → map success, input, missing row, session, server or network errors to UpdateResult. |
| [api/UpdateApiService.kt](frontend/AndroidApp/app/src/main/java/com/example/androidapp/api/UpdateApiService.kt) | Send the selected record or meal ID, authorization header and JSON body to the matching PUT route. |

### Screens and navigation

Folder · [frontend/AndroidApp/app/src/main](frontend/AndroidApp/app/src/main)

| File | Pseudocode or purpose |
|---|---|
| [AndroidManifest.xml](frontend/AndroidApp/app/src/main/AndroidManifest.xml) | Request Internet access → launch LoginActivity. MainActivity, AccountActivity and UpdateActivity are internal. |
| [res/navigation/dashboard_graph.xml](frontend/AndroidApp/app/src/main/res/navigation/dashboard_graph.xml) | Start at Home → open records, meals, profile or preview as dialogs. Pop history before opening preview so Back returns Home. |
| [res/menu/dashboard_navigation.xml](frontend/AndroidApp/app/src/main/res/menu/dashboard_navigation.xml) | Map Home, Records, Meals and Profile tabs to navigation destination IDs. |
| [res/layout/activity_login.xml](frontend/AndroidApp/app/src/main/res/layout/activity_login.xml) | Account and password inputs, show button, progress and error views → route keyboard Done to login. Password view state is disabled. |
| [res/layout/activity_main.xml](frontend/AndroidApp/app/src/main/res/layout/activity_main.xml) | Host the navigation graph and bottom tabs. |
| [res/layout/fragment_dashboard.xml](frontend/AndroidApp/app/src/main/res/layout/fragment_dashboard.xml) | Arrange profile card, three metric cards, status, refresh and preview controls. |
| [res/layout/card_profile.xml](frontend/AndroidApp/app/src/main/res/layout/card_profile.xml) | Show name, BMI, measurements, avatar and edit affordance. |
| [res/layout/card_metric.xml](frontend/AndroidApp/app/src/main/res/layout/card_metric.xml) | Reuse the metric layout for each goal. Bind each ring independently to avoid restoring one card's progress onto another. |
| [res/layout/sheet_history.xml](frontend/AndroidApp/app/src/main/res/layout/sheet_history.xml) | Provide search, filter and sort controls, history list and preview entry. |
| [res/layout/row_history.xml](frontend/AndroidApp/app/src/main/res/layout/row_history.xml) | Render one selectable record or meal with an edit icon. |
| [res/layout/sheet_editor.xml](frontend/AndroidApp/app/src/main/res/layout/sheet_editor.xml) | Reuse the form for profile and daily preview. Show account access only in profile mode. |
| [res/layout/activity_update.xml](frontend/AndroidApp/app/src/main/res/layout/activity_update.xml) | Display editable fields for one saved entry, date, validation feedback and save action. |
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
| [DTOs/AuthDtos.cs](backend/AndroidBackend/AndroidBackend/DTOs/AuthDtos.cs) | Validate account input and required password → shape the login response. Refresh and logout DTOs are reserved. |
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
| [Controllers/RecordsController.cs](backend/AndroidBackend/AndroidBackend/Controllers/RecordsController.cs) | GetSleepRecords and GetExerciseRecords filter owner and active rows, match category, order by date and project DTOs. GetRecord returns an owned active record or 404. |
| [Controllers/MealsController.cs](backend/AndroidBackend/AndroidBackend/Controllers/MealsController.cs) | GetMeals filters by owner and sorts by date. GetMeal returns one owned meal or 404. |
| [DTOs/SleepRecordDto.cs](backend/AndroidBackend/AndroidBackend/DTOs/SleepRecordDto.cs) | Return ID, owner, date, sleep hours, notes and deletion state. |
| [DTOs/ExerciseRecordDto.cs](backend/AndroidBackend/AndroidBackend/DTOs/ExerciseRecordDto.cs) | Return ID, owner, date, activity, exercise minutes, notes and deletion state. |
| [DTOs/MealDto.cs](backend/AndroidBackend/AndroidBackend/DTOs/MealDto.cs) | Return ID, owner, date, name and calories. |
| [DTOs/UpdateRequests.cs](backend/AndroidBackend/AndroidBackend/DTOs/UpdateRequests.cs) | Require a date and validate category fields. Sleep 0–24 hours, exercise named with at least one minute, meal named with non-negative calories. |
| [Controllers/UpdateController.cs](backend/AndroidBackend/AndroidBackend/Controllers/UpdateController.cs) | Route each PUT to Apply → reject unavailable storage → obtain the verified owner → return 204 for one updated row or 404 for no match. |
| [Services/UpdateService.cs](backend/AndroidBackend/AndroidBackend/Services/UpdateService.cs) | Match ID and owner, exclude deleted or wrong-category records → trim text → update only the selected category and date. Keep the other fields intact. |

## Database

> **Important** · Sleep and exercise can occupy a single record. Updating either date moves the whole row. A meal lives in its own table. The session table is created by a separate SQL script after the EF migrations.

```text
users.UserId  ─┬─< Records.ProfileId      sleep, exercise or both
               └─< Meals.ProfileId        one meal per entry
JWT profileId ───< jwt_sessions.profile_id   logical owner reference
```

### Stored entities

Folder · [backend/AndroidBackend/AndroidBackend](backend/AndroidBackend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [Data/WellnessDbContext.cs](backend/AndroidBackend/AndroidBackend/Data/WellnessDbContext.cs) | Map Users, Records and Meals → unique account numbers and restrictive owner foreign keys → convert dates for MySQL. IsConfigured checks the connection string. |
| [Models/User.cs](backend/AndroidBackend/AndroidBackend/Models/User.cs) | Map users with UserId, AccountNumber, PasswordHash and timestamps. |
| [Models/WellnessRecord.cs](backend/AndroidBackend/AndroidBackend/Models/WellnessRecord.cs) | Map Records with owner and date plus nullable sleep, activity, minutes, notes and a Deleted flag. |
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
| [WellnessDbContextModelSnapshot.cs](backend/AndroidBackend/AndroidBackend/Migrations/WellnessDbContextModelSnapshot.cs) | Describe the latest EF model for comparison when adding the next migration. |

## Tests

### API tests

| File in the project root | Pseudocode or purpose |
|---|---|
| [tests/check_jwt.py](tests/check_jwt.py) | Build Release → start isolated hosts → test credentials, roles, missing storage, two users and devices, revocation and expiry → stop test processes. |

### Android unit tests

Folder · [frontend/AndroidApp/app/src/test/java/com/example/androidapp](frontend/AndroidApp/app/src/test/java/com/example/androidapp)

| File | Pseudocode or purpose |
|---|---|
| [ExampleUnitTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/ExampleUnitTest.kt) | Run the template arithmetic assertion. |
| [jwt/AuthorizedCallTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/jwt/AuthorizedCallTest.kt) | Verify missing token, single Bearer prefix, 401, 403 and a late 401 arriving after a new login. |
| [WellnessRepositoryTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/WellnessRepositoryTest.kt) | Use MockWebServer to check GET routes, headers, IDs and unavailable storage versus an expired session. |
| [UpdateRepositoryTest.kt](frontend/AndroidApp/app/src/test/java/com/example/androidapp/UpdateRepositoryTest.kt) | Check PUT paths, headers, bodies and error mapping. Skip invalid ID or missing token. |

### Android device tests

Folder · [frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp](frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp)

| File | Pseudocode or purpose |
|---|---|
| [DashboardTest.kt](frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp/DashboardTest.kt) | With a signed-in device, run six checks for rotation, Back, profile, goals, input validation, independent rings and preview isolation. |
| [ExampleInstrumentedTest.kt](frontend/AndroidApp/app/src/androidTest/java/com/example/androidapp/ExampleInstrumentedTest.kt) | Confirm installed package identity. |

## Scaffolds
These files preserve starting points for future work. Empty declarations supply no runtime behaviour. The implemented record paths are in [Backend](#backend).

### Local chatbot

Folder · [backend/AIService](backend/AIService)

| File | Pseudocode or purpose |
|---|---|
| [main.py](backend/AIService/main.py) | Register [POST /chat](backend/AIService/routers/chat_router.py) and call [local Qwen](backend/AIService/services/chatbot.py). |
| [requirements.txt](backend/AIService/requirements.txt) | Pin the FastAPI server dependencies for local inference. |
| [.gitignore](backend/AIService/.gitignore) | Keep Python environment and cache files out of version control. |

### Chat API and remaining scaffolds

Folder · [backend/AndroidBackend/AndroidBackend](backend/AndroidBackend/AndroidBackend)

| File | Pseudocode or purpose |
|---|---|
| [Controllers/ChatController.cs](backend/AndroidBackend/AndroidBackend/Controllers/ChatController.cs) | Require JWT for POST /api/chat and return a reply and request ID. |
| [Services/ChatService.cs](backend/AndroidBackend/AndroidBackend/Services/ChatService.cs) | Read owner-scoped records, aggregate daily values and call the loopback AI service. |
| [Services/PromptService.cs](backend/AndroidBackend/AndroidBackend/Services/PromptService.cs) | Combine goals, measured totals and weekly statistics with instructions. |
| [DTOs/ChatDtos.cs](backend/AndroidBackend/AndroidBackend/DTOs/ChatDtos.cs) | Validate goals, message, time offset and recent conversation turns. |
| [Prompts/WellnessChat.txt](backend/AndroidBackend/AndroidBackend/Prompts/WellnessChat.txt) | Guide wellness replies and handling of missing data. |
| [Controllers/DashboardController.cs](backend/AndroidBackend/AndroidBackend/Controllers/DashboardController.cs) | No dashboard endpoint. The phone currently adds the three lists. |
| [Services/DashboardService.cs](backend/AndroidBackend/AndroidBackend/Services/DashboardService.cs) | No server-side aggregation yet. |
| [Controllers/ProfileController.cs](backend/AndroidBackend/AndroidBackend/Controllers/ProfileController.cs) | No editable profile endpoint. Identity comes from JwtController. |
| [Services/ProfileService.cs](backend/AndroidBackend/AndroidBackend/Services/ProfileService.cs) | No user profile persistence yet. |
| [Controllers/GoalsController.cs](backend/AndroidBackend/AndroidBackend/Controllers/GoalsController.cs) | No goals endpoint yet. |
| [Services/GoalsService.cs](backend/AndroidBackend/AndroidBackend/Services/GoalsService.cs) | Goal changes currently stay in Android. |
| [Controllers/SleepController.cs](backend/AndroidBackend/AndroidBackend/Controllers/SleepController.cs) | Reserved. The working routes use RecordsController and UpdateController. |
| [Services/SleepService.cs](backend/AndroidBackend/AndroidBackend/Services/SleepService.cs) | No separate sleep service logic. |
| [Controllers/ExerciseController.cs](backend/AndroidBackend/AndroidBackend/Controllers/ExerciseController.cs) | Reserved. Exercise reads and edits use the shared record paths. |
| [Services/ExerciseService.cs](backend/AndroidBackend/AndroidBackend/Services/ExerciseService.cs) | No separate exercise service logic. |
| [Controllers/NutritionController.cs](backend/AndroidBackend/AndroidBackend/Controllers/NutritionController.cs) | Reserved. The working routes use MealsController and UpdateController. |
| [Services/NutritionService.cs](backend/AndroidBackend/AndroidBackend/Services/NutritionService.cs) | No separate nutrition service logic. |
| [Services/RecordsService.cs](backend/AndroidBackend/AndroidBackend/Services/RecordsService.cs) | Reads use the controllers and shared context directly. |
| [Services/SessionService.cs](backend/AndroidBackend/AndroidBackend/Services/SessionService.cs) | Session behaviour is implemented by IJwtSessions and its two stores. |
| [Services/RefreshTokenService.cs](backend/AndroidBackend/AndroidBackend/Services/RefreshTokenService.cs) | No refresh-token flow. An expired session requires signing in again. |
| [DTOs/WellnessDtos.cs](backend/AndroidBackend/AndroidBackend/DTOs/WellnessDtos.cs) | Empty future shapes for the dashboard, profile, categories, wellness records and goals. |

## Supporting files

### Team and tooling

| File in the project root | Pseudocode or purpose |
|---|---|
| [README.md](README.md) | Start the app and choose the correct development mode. |
| [OVERVIEW.md](OVERVIEW.md) | Trace a feature from the UI to stored data and find a file. |
| [FRONTEND.md](FRONTEND.md) | Set up a device and follow the XML, View Binding and test conventions. |
| [BACKEND.md](BACKEND.md) | Configure MySQL, inspect payloads and run API checks. |
| [CA_CHECKLIST.md](CA_CHECKLIST.md) | Track the eight CA features, developer tasks, demo checks and submission. |
| [INTEGRATION_HANDOVER.md](INTEGRATION_HANDOVER.md) | Find each of the eight team branches, moved code, credits and remaining decisions. |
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
| [drawable/ic_plus.xml](frontend/AndroidApp/app/src/main/res/drawable/ic_plus.xml) | Daily preview action icon. |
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
