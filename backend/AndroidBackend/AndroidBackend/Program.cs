using AndroidBackend.Data;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.EntityFrameworkCore;
using Microsoft.AspNetCore.Identity;
using AndroidBackend.Models;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddControllersWithViews();

builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme).AddJwtBearer();
builder.Services.AddAuthorization();

var connectionString = builder.Configuration.GetConnectionString("Wellness");
builder.Services.AddDbContext<WellnessDbContext>(options =>
{
    if (string.IsNullOrWhiteSpace(connectionString))
        options.UseMySQL();
    else
        options.UseMySQL(connectionString);
});

builder.Services.AddHttpClient("OpenRouter", client =>
    client.BaseAddress = new Uri("https://openrouter.ai/api/v1/"));
builder.Services.AddHttpClient("FastAPI", client =>
    client.BaseAddress = new Uri(builder.Configuration["AI:FastApiUrl"]!));


builder.Services.AddScoped<
    IPasswordHasher<User>,
    PasswordHasher<User>
>();
builder.Services.AddScoped<AuthService>();
builder.Services.AddScoped<DashboardService>();
builder.Services.AddScoped<ProfileService>();
builder.Services.AddScoped<SleepService>();
builder.Services.AddScoped<ExerciseService>();
builder.Services.AddScoped<NutritionService>();
builder.Services.AddScoped<RecordsService>();
builder.Services.AddScoped<GoalsService>();
builder.Services.AddScoped<ChatService>();
builder.Services.AddScoped<SessionService>();
builder.Services.AddScoped<RefreshTokenService>();
builder.Services.AddScoped<PromptService>();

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
app.UseAuthentication();
app.UseAuthorization();

app.MapControllers();
app.MapStaticAssets();

app.MapControllerRoute(
    name: "default",
    pattern: "{controller=Home}/{action=Index}/{id?}")
    .WithStaticAssets();

app.Run();


