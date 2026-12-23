using AndroidBackend.Security;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using AndroidBackend.Data;
using AndroidBackend.Models;
using AndroidBackend.DTOs;

namespace AndroidBackend.Controllers
{
    // Author: f11620196-cell
    [Route("api/[controller]")]
    [ApiController]
    [ResponseCache(NoStore = true)]
    public class MealsController : ControllerBase
    {
        private readonly WellnessDbContext _context;

        public MealsController(WellnessDbContext context)
        {
            _context = context;
        }
        // GET: api/meals
        [HttpGet]
        public async Task<ActionResult<IEnumerable<MealDto>>> GetMeals()
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var profileId = User.ProfileId();
            var meals = await _context.Meals
                .Where(m => m.ProfileId == profileId)
                .OrderByDescending(m => m.Date)
                .Select(m => new MealDto
                {
                    Id = m.Id,
                    ProfileId = m.ProfileId,
                    Date = m.Date,
                    Name = m.Name,
                    Calories = m.Calories
                })
                .ToListAsync();

            return Ok(meals);
        }
        // GET: api/meals/1
        [HttpGet("{id:int}")]
        public async Task<ActionResult<Meal>> GetMeal(int id)
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var profileId = User.ProfileId();
            var meal = await _context.Meals
                .FirstOrDefaultAsync(m =>
                    m.Id == id &&
                    m.ProfileId == profileId);

            if (meal == null)
            {
                return NotFound();
            }
            return Ok(meal);
        }
    }
}
