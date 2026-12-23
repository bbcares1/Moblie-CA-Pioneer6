# Test the Android sign-in flow

1. Start one emulator or connect one phone with USB debugging enabled.
2. Run `Run-JWT.cmd` from the repository root on Windows. It needs the .NET 10 SDK and Android SDK platform tools. Leave the terminal open. It connects port 5288 through ADB and starts the team API.
3. In Android Studio open **frontend/AndroidApp**, sync Gradle and run **app** using the debug build.
4. Sign in as **student1** with the eight-digit password printed beside that name in the terminal. Each server start replaces the demo passwords and signing key.
5. The protected profile should show **200**. Tap **Check admin access** for **403**, then **Refresh profile** for **200**. Reopen the app to check session restoration.
6. Log out and sign in as **admin** with its own password. The admin check should return **200**. Log out and stop the server with Ctrl+C.

If the phone was connected after starting the server, run `adb reverse tcp:5288 tcp:5288`. For multiple devices use `adb -s SERIAL reverse tcp:5288 tcp:5288` for the selected device.

## Trace the request

| Android | Request | ASP.NET Core |
|---|---|---|
| LoginActivity.login | POST /api/auth/login | LoginController calls AuthService to verify the password. JwtService signs a 30-minute HS256 token with the username in sub and the role in role. |
| MainActivity.loadProfile | GET /api/auth/me | JwtAuthenticationFilter configures bearer validation. JwtController reads the verified claims. |
| MainActivity.checkAdmin | GET /api/auth/admin | The server requires the ADMIN role. A 403 keeps the user signed in. |
| MainActivity.logout | POST /api/auth/logout | JwtService removes this session by jti. Android clears its encrypted token. |

TokenStorage encrypts the token using Android Keystore. ApiService.kt sends `Authorization: Bearer <token>`. On 401 the app clears the rejected token and returns to sign-in. Offline logout clears only the phone. The server session may remain valid until expiry.

## Team integration

The accounts in AuthService are temporary. They require Development with JWT_DEMO_PORT set, on loopback. Normal startup has no test accounts. When the shared login database is ready, replace the account lookup and password check with Owen’s implementation. Pass the verified ID, username and role to JwtService.GenerateToken. Never take the role from the phone.

The demo stores sessions in memory. Optional MySQL sessions require backend/AndroidBackend/database/jwt.sql and JWT_DEMO_MYSQL. That table stores sessions only. Use a separate test database. For deployment configure JWT_SECRET and JWT_MYSQL on the server and set the Android Gradle property wellnessApiUrl to its HTTPS URL ending in a slash.

Run `python tests/check_jwt.py` from the repository root with Python 3.10+ for API checks. Run `gradlew.bat :app:testDebugUnitTest` in frontend/AndroidApp for client checks.
