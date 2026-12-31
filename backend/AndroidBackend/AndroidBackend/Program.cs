using AndroidBackend.Data;
using AndroidBackend.Models;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using System.Security.Cryptography;

var builder = WebApplication.CreateBuilder(args);  // Contributors: bbcares1, Owen, Jia, Junie, Ryan and Imran
builder.Services.AddControllersWithViews();

var port = builder.Configuration.GetValue<int?>("JWT_DEMO_PORT");
var demo = builder.Environment.IsDevelopment() && port.HasValue;
if (demo)
    builder.WebHost.ConfigureKestrel(options => options.Listen(System.Net.IPAddress.Loopback, port.GetValueOrDefault()));

// Never use test identities against a database of real users.
var mysql = demo ? builder.Configuration["JWT_DEMO_MYSQL"] : builder.Configuration.GetConnectionString("Wellness");
var hasDatabase = !string.IsNullOrWhiteSpace(mysql);
if (!hasDatabase && !builder.Environment.IsDevelopment())
    throw new InvalidOperationException("Configure ConnectionStrings__Wellness on the server.");
if (demo && !hasDatabase)
    builder.Services.AddSingleton(new DemoAccounts());

builder.Services.AddDbContext<WellnessDbContext>(options =>
{
    if (hasDatabase) options.UseMySQL(mysql!);
    else options.UseMySQL();
});

var secret = demo ? null : builder.Configuration["JWT_SECRET"];
if (builder.Environment.IsDevelopment() && string.IsNullOrWhiteSpace(secret))
    secret = Convert.ToBase64String(RandomNumberGenerator.GetBytes(32));
if (string.IsNullOrWhiteSpace(secret))
    throw new InvalidOperationException("Configure JWT_SECRET on the server.");

using var cache = new MemoryCache(new MemoryCacheOptions());
IJwtSessions sessions = hasDatabase ? new MySqlJwtSessions(mysql!) : new MemorySessions(cache);
var seconds = demo ? builder.Configuration.GetValue("JWT_DEMO_SECONDS", 1800) : 1800;
builder.Services.AddWellnessJwt(secret, sessions, seconds);

builder.Services.AddScoped<IPasswordHasher<User>, PasswordHasher<User>>();
builder.Services.AddScoped<AuthService>();
builder.Services.AddScoped<UpdateService>();
builder.Services.AddScoped<DailySummaryService>();
builder.Services.AddScoped<ProfileService>();
builder.Services.AddScoped<SleepService>();
builder.Services.AddScoped<ExerciseService>();
builder.Services.AddScoped<NutritionService>();
builder.Services.AddScoped<LogRecordService>();
builder.Services.AddScoped<RecordsService>();
builder.Services.AddScoped<GoalsService>();
builder.Services.AddScoped<ChatService>();
builder.Services.AddScoped<AgentService>();
builder.Services.AddMemoryCache();
builder.Services.AddScoped<SessionService>();
builder.Services.AddScoped<RefreshTokenService>();
builder.Services.AddScoped<PromptService>();

builder.Services.AddHttpClient("OpenRouter", client =>
    client.BaseAddress = new Uri("https://openrouter.ai/api/v1/"));
builder.Services.AddHttpClient("FastAPI", client =>
    client.BaseAddress = new Uri(builder.Configuration["AI:FastApiUrl"] ?? "http://127.0.0.1:8000/"))
    .ConfigurePrimaryHttpMessageHandler(() => new HttpClientHandler { AllowAutoRedirect = false, UseProxy = false });

var app = builder.Build();

if (args.Contains("--seed-test-users"))
{
    if (!demo || !hasDatabase)
        throw new InvalidOperationException("Test accounts require Development, JWT_DEMO_PORT and JWT_DEMO_MYSQL.");
    using var scope = app.Services.CreateScope();
    await DemoAccounts.SeedTestUsers(scope.ServiceProvider.GetRequiredService<WellnessDbContext>());
    return;
}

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
