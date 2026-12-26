using AndroidBackend.Data;
using AndroidBackend.DTOs;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

public sealed class ChatService(WellnessDbContext db, PromptService prompts,
    IHttpClientFactory clients, ILogger<ChatService> log)
{
    public async Task<ChatResponse> AskAsync(int profileId, ChatRequest request, string id, CancellationToken ct)
    {
        // Use the phone's calendar day, matching DashboardFragment. Never accept a profile ID or totals.
        var today = DateOnly.FromDateTime(DateTime.UtcNow.AddMinutes(request.OffsetMinutes));
        var week = db.IsConfigured ? await LoadWeek(profileId, today, ct) : null;
        var payload = new
        {
            system = prompts.Build(today, week, request.Goals),
            message = request.Message.Trim(),
            request.History,
            requestId = id
        };

        using var client = clients.CreateClient("FastAPI");
        if (client.BaseAddress?.IsLoopback != true)
            throw new HttpRequestException("Wellness chat requires a local AI service.");
        client.Timeout = TimeSpan.FromSeconds(85);
        using var response = await client.PostAsJsonAsync("chat", payload, ct);
        log.LogInformation("Chat {RequestId} AI service status {Status}", id, (int)response.StatusCode);
        response.EnsureSuccessStatusCode();
        var answer = await response.Content.ReadFromJsonAsync<ChatResponse>(ct);
        if (answer?.RequestId != id || string.IsNullOrWhiteSpace(answer.Reply) || answer.Reply.Length > 4000)
            throw new HttpRequestException("Invalid AI response.");
        return answer;
    }

    private async Task<ChatDay[]> LoadWeek(int profileId, DateOnly today, CancellationToken ct)
    {
        var start = today.AddDays(-6);
        var records = await db.Records
            .Where(r => r.ProfileId == profileId && !r.Deleted && r.Date >= start && r.Date <= today)
            .Select(r => new { r.Date, r.SleepHours, r.ExerciseMinutes }).ToListAsync(ct);
        var meals = await db.Meals
            .Where(m => m.ProfileId == profileId && m.Date >= start && m.Date <= today)
            .Select(m => new { m.Date, m.Calories }).ToListAsync(ct);

        // Missing data must stay distinct from a recorded zero.
        return Enumerable.Range(0, 7).Select(i =>
        {
            var date = start.AddDays(i);
            var rows = records.Where(r => r.Date == date).ToArray();
            var food = meals.Where(m => m.Date == date).ToArray();
            return new ChatDay(date,
                rows.Any(r => r.SleepHours.HasValue) ? Math.Round(rows.Sum(r => r.SleepHours ?? 0), 2) : null,
                rows.Any(r => r.ExerciseMinutes.HasValue) ? rows.Sum(r => r.ExerciseMinutes) : null,
                food.Length > 0 ? food.Sum(m => m.Calories) : null);
        }).ToArray();
    }
}
