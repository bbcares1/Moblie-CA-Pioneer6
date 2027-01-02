using AndroidBackend.Security;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Services;

namespace AndroidBackend.Controllers
{
    // Authors: Junie
    [Route("api/[controller]")]
    [ApiController]
    [ResponseCache(NoStore = true)]
    public class MealsController : ControllerBase
    {
        private readonly WellnessDbContext _context;
        private readonly NutritionService _nutrition;

        public MealsController(WellnessDbContext context, NutritionService nutrition)
        {
            _context = context;
            _nutrition = nutrition;
        }

        [HttpGet]
        public async Task<ActionResult<IEnumerable<MealDto>>> GetMeals()
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var profileId = User.ProfileId();
            var meals = await _context.Meals
                .Where(m => m.ProfileId == profileId)
                .OrderByDescending(m => m.Date)
                .ThenByDescending(m => m.Id)
                .Select(NutritionService.ToDto)
                .ToListAsync();

            return Ok(meals);
        }
        
        [HttpGet("{id:int}")]
        public async Task<ActionResult<MealDto>> GetMeal(int id)
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var profileId = User.ProfileId();
            var meal = await _context.Meals
                .Where(m =>
                    m.Id == id &&
                    m.ProfileId == profileId)
                .Select(NutritionService.ToDto)
                .FirstOrDefaultAsync();

            if (meal == null)
            {
                return NotFound();
            }
            return Ok(meal);
        }
        
        [HttpGet("{id:int}/photo")]
        public async Task<IActionResult> GetPhoto(int id, CancellationToken ct)
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var photo = await _nutrition.GetPhotoAsync(id, User.ProfileId(), ct);
            return photo == null ? NotFound() : File(photo, MealRequest.PhotoType(photo)!);
        }
       
        [HttpPost]
        public async Task<ActionResult<MealDto>> CreateMeal(MealRequest data, CancellationToken ct)
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var meal = await _nutrition.CreateMealAsync(User.ProfileId(), data, ct);
            return CreatedAtAction(nameof(GetMeal), new { id = meal.Id }, meal);
        }
       
        [HttpDelete("{id:int:min(1)}")]
        public async Task<IActionResult> DeleteMeal(int id, CancellationToken ct)
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            return await _nutrition.DeleteMealAsync(id, User.ProfileId(), ct) == 1 ? NoContent() : NotFound();
        }
    }
}