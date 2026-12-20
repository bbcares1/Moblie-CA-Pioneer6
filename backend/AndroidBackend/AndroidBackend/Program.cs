using AndroidBackend.Security;                                                              // Ryan | JWT authentication and session checks.
using Microsoft.Extensions.Caching.Memory;                                                  // In-process development sessions.
using System.Security.Cryptography;                                                         // Create an ephemeral development secret.

var builder = WebApplication.CreateBuilder(args);

// Add services to the container.
builder.Services.AddControllersWithViews();

// Ryan | Development can start before the shared database and signing key are available.
var secret = builder.Configuration["JWT_SECRET"];                                           // Read the server key from configuration.
var mysql = builder.Configuration["JWT_MYSQL"];                                             // Separate team session database.
if (builder.Environment.IsDevelopment() && string.IsNullOrWhiteSpace(secret))               // No key needed for a local starter.
    secret = Convert.ToBase64String(RandomNumberGenerator.GetBytes(32));                    // Invalidate development tokens on restart.
if (string.IsNullOrWhiteSpace(secret))                                                      // Never start a deployed API with a missing key.
    throw new InvalidOperationException("Configure JWT_SECRET on the server.");             // Report the missing setting safely.
if (!builder.Environment.IsDevelopment() && string.IsNullOrWhiteSpace(mysql))               // Require MySQL outside local development.
    throw new InvalidOperationException("Configure JWT_MYSQL for persistent sessions.");    // No silent fallback for shared deployments.

using var cache = new MemoryCache(new MemoryCacheOptions());                                // Discard local sessions on shutdown.
IJwtSessions sessions = string.IsNullOrWhiteSpace(mysql)                                    // Choose one store per process.
    ? new MemorySessions(cache)                                                             // Local only.
    : new MySqlJwtSessions(mysql);                                                          // One persistent row per login.
builder.Services.AddWellnessJwt(secret, sessions);                                          // Use the workshop token lifetime.

var app = builder.Build();

// Configure the HTTP request pipeline.
if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Home/Error");
    // The default HSTS value is 30 days. You may want to change this for production scenarios, see https://aka.ms/aspnetcore-hsts.
    app.UseHsts();
}

app.UseHttpsRedirection();
app.UseRouting();

app.UseAuthentication();                                                                    // Ryan | Verify the JWT before the permission check.
app.UseAuthorization();

app.MapStaticAssets().AllowAnonymous();                                                     // Keep Owen's existing public MVC assets available.
app.MapControllers();                                                                       // Attribute-routed APIs require authentication by default.

app.MapControllerRoute(
    name: "default",
    pattern: "{controller=Home}/{action=Index}/{id?}")
    .WithStaticAssets();


app.Run();
