using System.Linq.Expressions;
using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

// Author: Junie
public class NutritionService(WellnessDbContext db)
{
    public static readonly Expression<Func<Meal, MealDto>> ToDto = m => new MealDto
    {
        Id = m.Id,
        ProfileId = m.ProfileId,
        Date = m.Date,
        Name = m.Name,
        Calories = m.Calories,
        MealType = m.MealType,
        Notes = m.Notes,
        HasPhoto = m.Photo != null
    };

    private IQueryable<Meal> OwnedMeal(int id, int profileId) =>
        db.Meals.Where(m => m.Id == id && m.ProfileId == profileId);

    public async Task<MealDto> CreateMealAsync(int profileId, MealRequest data, CancellationToken ct)
    {
        var meal = new Meal
        {
            ProfileId = profileId,
            Date = data.Date!.Value,
            Name = data.Name.Trim(),
            Calories = data.Calories!.Value,
            MealType = data.MealType,
            Notes = data.CleanNotes,
            Photo = data.Photo
        };
        db.Meals.Add(meal);
        await db.SaveChangesAsync(ct);
        return ToDto.Compile()(meal);
    }

    public Task<byte[]?> GetPhotoAsync(int id, int profileId, CancellationToken ct) =>
        OwnedMeal(id, profileId).Select(m => m.Photo).FirstOrDefaultAsync(ct);

    public Task<int> DeleteMealAsync(int id, int profileId, CancellationToken ct) =>
        OwnedMeal(id, profileId).ExecuteDeleteAsync(ct);
}
