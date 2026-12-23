using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.Extensions.Caching.Memory;
using System.Security.Cryptography;

var builder = WebApplication.CreateBuilder(args);  // Author: Ryan

builder.Services.AddControllersWithViews();

var port = builder.Configuration.GetValue<int?>("JWT_DEMO_PORT");
var demo = builder.Environment.IsDevelopment() && port.HasValue;
if (demo)
    builder.WebHost.ConfigureKestrel(options => options.Listen(System.Net.IPAddress.Loopback, port.GetValueOrDefault()));

builder.Services.AddSingleton(new AuthService(demo));
var secret = demo ? null : builder.Configuration["JWT_SECRET"];
var mysql = builder.Configuration[demo ? "JWT_DEMO_MYSQL" : "JWT_MYSQL"];
if (builder.Environment.IsDevelopment() && string.IsNullOrWhiteSpace(secret))
    secret = Convert.ToBase64String(RandomNumberGenerator.GetBytes(32));
if (string.IsNullOrWhiteSpace(secret))
    throw new InvalidOperationException("Configure JWT_SECRET on the server.");
if (!builder.Environment.IsDevelopment() && string.IsNullOrWhiteSpace(mysql))
    throw new InvalidOperationException("Configure JWT_MYSQL for persistent sessions.");

using var cache = new MemoryCache(new MemoryCacheOptions());
IJwtSessions sessions = string.IsNullOrWhiteSpace(mysql)
    ? new MemorySessions(cache)
    : new MySqlJwtSessions(mysql);
var seconds = demo ? builder.Configuration.GetValue("JWT_DEMO_SECONDS", 1800) : 1800;
builder.Services.AddWellnessJwt(secret, sessions, seconds);

var app = builder.Build();

if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Home/Error");

    app.UseHsts();
}

if (!demo) app.UseHttpsRedirection();
app.UseRouting();

app.UseAuthentication();
app.UseAuthorization();

app.MapStaticAssets().AllowAnonymous();
app.MapControllers();

app.MapControllerRoute(
    name: "default",
    pattern: "{controller=Home}/{action=Index}/{id?}")
    .WithStaticAssets();

app.Run();
