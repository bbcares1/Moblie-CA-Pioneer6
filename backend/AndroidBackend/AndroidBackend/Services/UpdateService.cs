using AndroidBackend.Data;
using AndroidBackend.Models;
using AndroidBackend.DTOs;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

// Author: Jia + Junie
public sealed class UpdateService(WellnessDbContext db)
{
    public bool IsConfigured => db.IsConfigured;

    private IQueryable<WellnessRecord> OwnedRecord(int id, int profileId) =>
        db.Records.Where(r => r.Id == id && r.ProfileId == profileId && !r.Deleted);

    public Task<int> UpdateSleepAsync(int id, int profileId, UpdateSleepRequest data, CancellationToken ct) =>
        OwnedRecord(id, profileId)
            .Where(r => r.SleepHours != null)
            .ExecuteUpdateAsync(set => set
                .SetProperty(r => r.Date, data.Date!.Value)
                .SetProperty(r => r.SleepHours, data.SleepHours), ct);

    public Task<int> UpdateExerciseAsync(int id, int profileId, UpdateExerciseRequest data, CancellationToken ct) =>
        OwnedRecord(id, profileId)
            .Where(r => r.Activity != null || r.ExerciseMinutes != null)
            .ExecuteUpdateAsync(set => set
                .SetProperty(r => r.Date, data.Date!.Value)
                .SetProperty(r => r.Activity, data.Activity.Trim())
                .SetProperty(r => r.ExerciseMinutes, data.ExerciseMinutes), ct);

    public Task<int> UpdateMealAsync(int id, int profileId, UpdateMealRequest data, CancellationToken ct) =>
        db.Meals.Where(m => m.Id == id && m.ProfileId == profileId)
           .ExecuteUpdateAsync(set =>
            {
                set.SetProperty(m => m.Date, data.Date!.Value)
                    .SetProperty(m => m.Name, data.Name.Trim())
                    .SetProperty(m => m.Calories, data.Calories!.Value)
                    .SetProperty(m => m.MealType, data.MealType)
                    .SetProperty(m => m.Notes, data.CleanNotes);
                if (data.Photo != null || data.RemovePhoto)
                    set.SetProperty(m => m.Photo, data.Photo);
            }, ct);
}
