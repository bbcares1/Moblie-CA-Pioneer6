using AndroidBackend.Security;
using Microsoft.Extensions.Caching.Memory;
using System.Security.Cryptography;

var builder = WebApplication.CreateBuilder(args);  // Author: Ryan

builder.Services.AddControllersWithViews();

var secret = builder.Configuration["JWT_SECRET"];
var mysql = builder.Configuration["JWT_MYSQL"];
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
builder.Services.AddWellnessJwt(secret, sessions);

var app = builder.Build();

if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Home/Error");

    app.UseHsts();
}

app.UseHttpsRedirection();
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
