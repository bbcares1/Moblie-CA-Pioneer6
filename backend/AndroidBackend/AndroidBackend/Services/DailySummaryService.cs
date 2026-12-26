using AndroidBackend.Data;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

public sealed record DailySummary(DateOnly Date, double? SleepHours, int? ExerciseMinutes, int? Calories);
public sealed record SummaryPeriod(DateOnly Today, DailySummary[]? Days);

public sealed class DailySummaryService(WellnessDbContext db)
{
    // Both clients use the phone's calendar day. Only the server determines the authenticated profile.
    public async Task<SummaryPeriod> LoadAsync(int profileId, int offsetMinutes, int dayCount, CancellationToken ct)
    {
        var today = DateOnly.FromDateTime(DateTime.UtcNow.AddMinutes(offsetMinutes));
        if (!db.IsConfigured) return new(today, null);

        var start = today.AddDays(1 - dayCount);
        var sleep = await db.SleepRecords
            .Where(r => r.ProfileId == profileId && !r.Deleted && r.Date >= start && r.Date <= today)
            .GroupBy(r => r.Date)
            .Select(g => new { Date = g.Key, Hours = g.Sum(r => r.SleepHours) })
            .ToDictionaryAsync(r => r.Date, r => Math.Round(r.Hours, 2), ct);
        var exercise = await db.ExerciseRecords
            .Where(r => r.ProfileId == profileId && !r.Deleted && r.Date >= start && r.Date <= today)
            .GroupBy(r => r.Date)
            .Select(g => new { Date = g.Key, Minutes = g.Sum(r => r.ExerciseMinutes) })
            .ToDictionaryAsync(r => r.Date, r => r.Minutes, ct);
        var meals = await db.Meals
            .Where(r => r.ProfileId == profileId && r.Date >= start && r.Date <= today)
            .GroupBy(r => r.Date)
            .Select(g => new { Date = g.Key, Calories = g.Sum(r => r.Calories) })
            .ToDictionaryAsync(r => r.Date, r => r.Calories, ct);

        // Keep empty days in order and distinguish an absent metric from a recorded zero.
        var days = new DailySummary[dayCount];
        for (var i = 0; i < dayCount; i++)
        {
            var date = start.AddDays(i);
            days[i] = new(date,
                sleep.TryGetValue(date, out var hours) ? hours : null,
                exercise.TryGetValue(date, out var minutes) ? minutes : null,
                meals.TryGetValue(date, out var calories) ? calories : null);
        }
        return new(today, days);
    }
}
