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
    public class RecordsController : ControllerBase
    {
        private readonly WellnessDbContext _context;

        public RecordsController(WellnessDbContext context)
        {
            _context = context;
        }

        // GET: api/records/sleep
        [HttpGet("sleep")]
        public async Task<ActionResult<IEnumerable<SleepRecordDto>>> GetSleepRecords()
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var profileId = User.ProfileId();
            var records = await _context.Records
                .Where(r => r.ProfileId == profileId
                         && r.SleepHours != null
                         && !r.Deleted)
                .OrderByDescending(r => r.Date)
                .Select(r => new SleepRecordDto
                {
                    Id = r.Id,
                    ProfileId = r.ProfileId,
                    Date = r.Date,
                    SleepHours = r.SleepHours,
                    Notes = r.Notes,
                    Deleted = r.Deleted
                })
                .ToListAsync();

            return Ok(records);
        }

        // GET: api/records/exercise
        [HttpGet("exercise")]
        public async Task<ActionResult<IEnumerable<ExerciseRecordDto>>> GetExerciseRecords()
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var profileId = User.ProfileId();
            var records = await _context.Records
                .Where(r => r.ProfileId == profileId
                         && (r.Activity != null || r.ExerciseMinutes != null)
                         && !r.Deleted)
                .OrderByDescending(r => r.Date)
                .Select(r => new ExerciseRecordDto
                {
                    Id = r.Id,
                    ProfileId = r.ProfileId,
                    Date = r.Date,
                    Activity = r.Activity,
                    ExerciseMinutes = r.ExerciseMinutes,
                    Notes = r.Notes,
                    Deleted = r.Deleted
                })
                .ToListAsync();

            return Ok(records);
        }

        // GET: api/records/1
        [HttpGet("{id:int}")]
        public async Task<ActionResult<WellnessRecord>> GetRecord(int id)
        {
            if (!_context.IsConfigured) return Problem(statusCode: 503, title: "Database connection is not configured.");
            var profileId = User.ProfileId();
            var record = await _context.Records
                .FirstOrDefaultAsync(r =>
                    r.Id == id &&
                    r.ProfileId == profileId &&
                    !r.Deleted);

            if (record == null)
            {
                return NotFound();
            }

            return Ok(record);
        }
    }
}
