using System.Net;
using System.Security.Cryptography;
using Microsoft.Extensions.Caching.Memory;
using JwtDemo;
using AndroidBackend.Security;

var builder = WebApplication.CreateBuilder(args);  // Author: Ryan
var port = builder.Configuration.GetValue("JWT_DEMO_PORT", 5288);
builder.WebHost.ConfigureKestrel(options => options.Listen(IPAddress.Loopback, port));
builder.Services.AddControllers();
builder.Services.AddSingleton(new AuthService());

var connection = builder.Configuration["JWT_DEMO_MYSQL"];
using var cache = new MemoryCache(new MemoryCacheOptions());
IJwtSessions sessions = string.IsNullOrWhiteSpace(connection)
    ? new MemorySessions(cache)
    : new MySqlJwtSessions(connection);
Console.WriteLine($"Session store: {sessions.GetType().Name}");

var key = Convert.ToBase64String(RandomNumberGenerator.GetBytes(32));
var seconds = builder.Configuration.GetValue("JWT_DEMO_SECONDS", 1800);
builder.Services.AddWellnessJwt(key, sessions, seconds);

var app = builder.Build();
app.Use(async (context, next) =>
{
    context.Response.Headers.CacheControl = "no-store";
    await next();
});
app.UseAuthentication();
app.UseAuthorization();
app.MapControllers();
var page = Path.Combine(AppContext.BaseDirectory, "index.html");
app.MapGet("/", () => Results.File(page, "text/html")).AllowAnonymous();
app.Run();
