using System.Net;                                                                        // Ryan | Loopback only for this local feature demo.
using System.Security.Cryptography;                                                      // Generate an independent key per test run.
using Microsoft.Extensions.Caching.Memory;                                               // Work without a shared database.
using JwtDemo;                                                                           // Temporary accounts and screens.
using AndroidBackend.Security;                                                           // Reusable authentication setup.

var builder = WebApplication.CreateBuilder(args);                                        // Standalone host for Member 8.
var port = builder.Configuration.GetValue("JWT_DEMO_PORT", 5288);                        // Keep the original CA ports free.
builder.WebHost.ConfigureKestrel(options => options.Listen(IPAddress.Loopback, port));   // No public network binding.
builder.Services.AddControllers();                                                       // Register the workshop-style controllers.
builder.Services.AddSingleton(new AuthService());                                        // Seed only local test profiles.

var connection = builder.Configuration["JWT_DEMO_MYSQL"];                                // Optional dedicated session database.
using var cache = new MemoryCache(new MemoryCacheOptions());                             // Expires with this process.
IJwtSessions sessions = string.IsNullOrWhiteSpace(connection)                            // Choose a single session store.
    ? new MemorySessions(cache)                                                          // No MySQL installation needed for the first run.
    : new MySqlJwtSessions(connection);                                                  // Run database/jwt.sql first.
Console.WriteLine($"Session store: {sessions.GetType().Name}");                          // Confirm the active mode without printing secrets.

var key = Convert.ToBase64String(RandomNumberGenerator.GetBytes(32));                    // Demo tokens cannot be used in the real group API.
var seconds = builder.Configuration.GetValue("JWT_DEMO_SECONDS", 1800);                  // Thirty minutes unless running an expiry check.
builder.Services.AddWellnessJwt(key, sessions, seconds);                                 // Integrate this registration into the team API with its own key.

var app = builder.Build();                                                               // Build the HTTP pipeline.
app.Use(async (context, next) =>                                                         // Protect responses from local browser caching.
{                                                                                        // Keep authentication responses private.
    context.Response.Headers.CacheControl = "no-store";                                  // Do not cache tokens or profiles.
    await next();                                                                        // Continue to bearer validation.
});                                                                                      // End of the response header setup.
app.UseAuthentication();                                                                 // Verify the JWT and find its active session.
app.UseAuthorization();                                                                  // Reject unauthenticated or disallowed requests.
app.MapControllers();                                                                    // Register login, logout, profile and admin checks.
var page = Path.Combine(AppContext.BaseDirectory, "index.html");                         // Only the diagnostic page is served.
app.MapGet("/", () => Results.File(page, "text/html")).AllowAnonymous();                 // Open before login.
app.Run();                                                                               // Start the loopback API.
