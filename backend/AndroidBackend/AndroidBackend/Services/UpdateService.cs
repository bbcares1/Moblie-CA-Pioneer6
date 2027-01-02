using AndroidBackend.Data;
using AndroidBackend.DTOs;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

// Author: Jia + Junie
public sealed class UpdateService(WellnessDbContext db)
{
    public bool IsConfigured => db.IsConfigured;

    public Task<int> UpdateMealAsync(
        int id,
        int profileId,
        UpdateMealRequest data,
        CancellationToken ct) =>
        db.Meals
            .Where(m => m.Id == id && m.ProfileId == profileId)
            .ExecuteUpdateAsync(set =>
            {
                set.SetProperty(m => m.Date, data.Date!.Value)
                    .SetProperty(m => m.Name, data.CleanName)
                    .SetProperty(m => m.Calories, data.Calories!.Value)
                    .SetProperty(m => m.MealType, data.MealType)
                    .SetProperty(m => m.Notes, data.CleanNotes);

                if (data.Photo != null || data.RemovePhoto)
                    set.SetProperty(m => m.Photo, data.Photo);
            }, ct);
}
