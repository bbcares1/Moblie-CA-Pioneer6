using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using WellnessRetrieveAPI.Data;
using WellnessRetrieveAPI.Models;
using WellnessRetrieveAPI.DTOs;

namespace WellnessRetrieveAPI.Controllers
{
    [Route("api/[controller]")]
    [ApiController]
    public class RecordsController : ControllerBase
    {
        private readonly WellnessDbContext _context;

        public RecordsController(WellnessDbContext context)
        {
            _context = context;
        }

        // GET: api/records/sleep?profileId=1
        [HttpGet("sleep")]
        public async Task<ActionResult<IEnumerable<SleepRecordDto>>> GetSleepRecords(
            [FromQuery] int profileId)
        {
            if (profileId <= 0)
            {
                return BadRequest("Invalid ProfileId.");
            }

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

        // GET: api/records/exercise?profileId=1
        [HttpGet("exercise")]
        public async Task<ActionResult<IEnumerable<ExerciseRecordDto>>> GetExerciseRecords(
            [FromQuery] int profileId)
        {
            if (profileId <= 0)
            {
                return BadRequest("Invalid ProfileId.");
            }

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

        // GET: api/records/1?profileId=1
        [HttpGet("{id:int}")]
        public async Task<ActionResult<WellnessRecord>> GetRecord(
            int id, [FromQuery] int profileId)
        {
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
