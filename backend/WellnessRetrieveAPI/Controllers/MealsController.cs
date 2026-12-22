using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using WellnessRetrieveAPI.Data;
using WellnessRetrieveAPI.Models;
using WellnessRetrieveAPI.DTOs;

namespace WellnessRetrieveAPI.Controllers
{
    [Route("api/[controller]")]
    [ApiController]
    public class MealsController : ControllerBase
    {
        private readonly WellnessDbContext _context;

        public MealsController(WellnessDbContext context)
        {
            _context = context;
        }
        // GET: api/meals?profileId=1
        [HttpGet]
        public async Task<ActionResult<IEnumerable<MealDto>>> GetMeals(
            [FromQuery] int profileId)
        {
            if (profileId <= 0)
            {
                return BadRequest("Invalid ProfileId.");
            }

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
        // GET: api/meals/1?profileId=1
        [HttpGet("{id:int}")]
        public async Task<ActionResult<Meal>> GetMeal(
            int id, [FromQuery] int profileId)
        {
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
