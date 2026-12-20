# JWT access control · Pioneer6

**Ryan · SA4108** · Kotlin with XML and View Binding · ASP.NET Core 10 · MySQL

You can test the whole JWT flow while the team builds login. The [demo server](backend/AndroidBackend/JwtDemo) compiles the same JWT source files as [AndroidBackend](backend/AndroidBackend/AndroidBackend). Only the demo creates temporary users. Its signing key and Android storage are separate from the team app.

## Run it on Windows

1. Install the **.NET 10 SDK** and **Android Studio** with Android SDK 37 and Platform Tools. Use Android Studio’s bundled JDK. Let Gradle and NuGet download dependencies on the first run. Browser testing needs only .NET and a browser.
2. Start one emulator, or connect an Android 11 or newer phone by USB and approve USB debugging. The demo uses a local connection to the PC.
3. Open the repository root in VS Code. Choose **Terminal → Run Task → Run JWT demo**, or double-click [Run-JWT.cmd](Run-JWT.cmd). Leave its terminal open. Use the **eight-digit password beside the selected username**. Passwords change on restart.
4. In Android Studio open [frontend/AndroidApp](frontend/AndroidApp), wait for sync and run **app** in **debug**. Tap **Open JWT demo**. Alternatively run the **JWT Demo** configuration to open sign-in directly.
5. On the PC, open [the browser test page](http://127.0.0.1:5288/). The browser and phone each get their own session. Use only the generated accounts here.
6. Stop the demo with **Ctrl+C**. Starting it again invalidates existing demo tokens.

If you connected the device after starting the server, restart the launcher or run `adb reverse tcp:5288 tcp:5288`. With several devices, run `adb devices` then `adb -s SERIAL reverse tcp:5288 tcp:5288`. For the default SDK location, ADB is in `%LOCALAPPDATA%\Android\Sdk\platform-tools`. Keep port 5288 free. The demo binds to the PC’s loopback address. Only debug builds allow HTTP to the two local test addresses.

## Prove the server enforces access

| Action | Expected result |
| --- | --- |
| Click **Without token** in the browser | `GET /api/auth/me` returns **401**. |
| Sign in as `student1` | `POST /api/auth/login` returns a JWT. The protected profile shows **200**, ID 1 and role USER. |
| Tap **Check admin access**, then **Refresh profile** | `GET /api/auth/admin` returns **403**. The same session still returns **200** for the profile. |
| Close and reopen the Android demo | The app loads the encrypted session and checks it with the API again. |
| Log out, then sign in as `admin` | The admin check now returns **200**. |
| Use **Log out and verify** in the browser | `POST /api/auth/logout` returns **204**. A new request with that same token returns **401**. Other logins stay active. |

The token expires after 30 minutes. **401** clears an invalid Android session. **403** preserves a valid one. If the server is unreachable, the Android logout dialog lets you clear only the device. The server session may remain valid until expiry.

For repeatable API tests, run `python tests/check_jwt.py` from the root with Python 3.10+ and the .NET SDK. It starts two private instances, including one with three-second tokens. No Python packages are needed. For Android unit tests run `.\gradlew.bat :app:testDebugUnitTest` from `frontend\AndroidApp`.

## What to keep when Owen’s login is ready

| Component | Where it fits |
| --- | --- |
| [JwtService.cs](backend/AndroidBackend/AndroidBackend/Services/JwtService.cs) | `GenerateToken` signs the verified username, role, profile ID, session ID and times. `Logout` removes that session. |
| [JwtAuthenticationFilter.cs](backend/AndroidBackend/AndroidBackend/Security/JwtAuthenticationFilter.cs) | `AddWellnessJwt` configures bearer validation, including signature, issuer, audience, lifetime and active session. [Program.cs](backend/AndroidBackend/AndroidBackend/Program.cs) authenticates before authorizing. |
| [JwtController.cs](backend/AndroidBackend/AndroidBackend/Controllers/JwtController.cs) | Authenticated profile and an ADMIN permission check. The latter is a demonstration of role enforcement. |
| [Android JWT package](frontend/AndroidApp/app/src/main/java/com/example/androidapp/jwt) | `Models.kt`, `ApiService.kt` and `TokenStorage.kt` supply Retrofit calls, the bearer header, 401 handling and Android Keystore-backed storage. |

**Owen’s API.** Add the two routes to the team login controller. [LoginController.cs](backend/AndroidBackend/JwtDemo/LoginController.cs) shows the complete example. Inject `JwtService` from `AndroidBackend.Services`. Mark only the public login action `[AllowAnonymous]`. Accept `{"username":"…","password":"…"}`. After checking the password against the team database, use the ID, username and role from the verified database record. If there are no roles, use the server constant `"USER"`.

```csharp
// POST /api/auth/login, after successful verification
var token = await jwtService.GenerateToken(profile.Id, profile.Username, profile.Role);
return Ok(new { token });

// POST /api/auth/logout, inside an [Authorize] action
await jwtService.Logout(User);
return NoContent();
```

**Owen’s Android screen.** Use `createApiService(teamHttpsUrl)` with the API root ending in `/`, and `TokenStorage(this)` in the activity. Save the returned raw token with `saveToken` after login. Call `authorizedCall(storage, api::getProfile)` from a coroutine. It supplies `Authorization: Bearer …` to the Retrofit method. A null result means sign-in is needed. Use `authorizedCall(storage, api::logout)` and clear the session on success. The [debug activities](frontend/AndroidApp/app/src/debug/java/com/example/androidapp/jwt) demonstrate these steps with their own local storage.

**CRUD, chatbot and agent endpoints.** The fallback policy requires authentication. Inside each action import `AndroidBackend.Security` and get the owner with `User.ProfileId()`. Set that owner on inserts. Include it in every read, update and delete query, for example `WHERE id = @id AND profile_id = @owner`. A valid JWT alone cannot enforce who owns a record. Ignore client-supplied owner IDs and roles.

**Demo-only code.** Keep [JwtDemo](backend/AndroidBackend/JwtDemo) separate from the group backend. The temporary login and protected screens live in `app/src/debug`. Remove the launcher shortcut from `MainActivity.kt` and `activity_main.xml` when replacing the starter. The release app excludes both demo activities.

## Session database

For the first run, the demo uses memory. To test MySQL, select a **separate demo database** and run [jwt.sql](backend/AndroidBackend/database/jwt.sql) once. Give the runtime account SELECT, INSERT and DELETE on `jwt_sessions`. Set `JWT_DEMO_MYSQL` to its MySQL connection string in the launcher environment or the JwtDemo project's .NET user secrets. Restart and look for `Session store: MySqlJwtSessions`. Only the session ID, profile ID and UTC expiry are stored in that table.

For the team deployment, apply the same table script in the team database. Set **JWT_MYSQL** to the team connection string and **JWT_SECRET** to a strong random server-only value generated from at least 32 random bytes. Use HTTPS. Keep credentials and signing keys out of Git and the Android app. Development can use memory and a temporary key. Outside Development both settings are required. The API currently assumes a positive integer profile ID. Confirm the column type with Owen before connecting the real users.

## Course references

Adapted from YK’s `4 JWTDemo1.zip`, `5 secure-api.zip` and `6.Android-JWT.zip`. The Android code keeps XML, View Binding, explicit intents, Retrofit `Response<T>`, `@Header` and the three storage methods. The workshop’s Spring filter becomes ASP.NET Core bearer middleware. A protected profile replaces the sample products. Encrypted device storage and per-login revocation support the CA handoff.
