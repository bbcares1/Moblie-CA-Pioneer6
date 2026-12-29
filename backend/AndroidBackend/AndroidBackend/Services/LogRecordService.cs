using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;

namespace AndroidBackend.Services;

// Author: Junie
public class LogRecordService(WellnessDbContext db)
{
    private const string DefaultActivity = "Exercise";

    public bool IsConfigured => db.IsConfigured;

    public async Task SaveAsync(int profileId, LogRecordRequest data, CancellationToken ct)
    {
        var date = data.Date!.Value;
        var now = DateTime.UtcNow;

        if (data.SleepHours is { } hours)
            db.SleepRecords.Add(new SleepRecord
            {
                ProfileId = profileId, Date = date, SleepHours = hours, CreatedAt = now, UpdatedAt = now
            });
        if (data.ExerciseMinutes is { } minutes)
            db.ExerciseRecords.Add(new ExerciseRecord
            {
                ProfileId = profileId, Date = date, Activity = DefaultActivity, ExerciseMinutes = minutes,
                CreatedAt = now, UpdatedAt = now
            });
        if (data.Calories is { } calories)
            db.Meals.Add(new Meal { ProfileId = profileId, Date = date, Calories = calories });

        await db.SaveChangesAsync(ct);
    }
}