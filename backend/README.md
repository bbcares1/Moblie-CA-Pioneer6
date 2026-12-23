# Wellness backend

The .NET 10 MVC project keeps its original starter page. The feature controllers, services and JSON DTOs are empty. The Android app still uses sample data.

| Module | Planned features |
| --- | --- |
| Auth | Login, logout, database sessions, JWT access tokens and refresh tokens |
| Dashboard | Daily totals and goal progress |
| Profile | Personal details, height, weight and BMI |
| Sleep | Sleep duration |
| Exercise | Activity and duration |
| Nutrition | Meals and calories |
| Records | Create, retrieve, update and delete wellness records |
| Goals | Daily targets |
| Chat | Wellness assistant and prompt engineering |

## ASP.NET Core MVC

Run from `backend/AndroidBackend` with the .NET 10 SDK.

```sh
dotnet tool restore
dotnet build AndroidBackend.slnx
dotnet run --project AndroidBackend --launch-profile https
```

The starter page is at `https://localhost:7228/`. The `/api/<controller>` routes have no actions yet.

- `Controllers/`, `Services/` and `DTOs/` hold the feature names. MVC handles JSON.
- `Data/WellnessDbContext.cs` registers MySQL with EF Core. The connection string setting is `ConnectionStrings__Wellness`. There are no entities or migrations. Startup works without a database.
- JWT bearer middleware is registered. Token issuance, validation settings, database sessions and token refresh remain unimplemented.
- The named HTTP clients reserve direct .NET access to OpenRouter and a separate FastAPI service. `AI__FastApiUrl` defaults to `http://127.0.0.1:8000/`. The prompt file is empty. No model calls are made.

## Python FastAPI

Run separately from `backend/AIService` with Python 3.12.

```sh
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt
.venv/bin/python -m uvicorn main:app
```

Open `http://127.0.0.1:8000/docs` to see the empty API definition.
