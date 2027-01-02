using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Authorization;

// Authors: f11620196-cell and Imran
namespace AndroidBackend.Controllers;

[ApiController]
[Authorize]
[Route("api/[controller]")]
[ResponseCache(NoStore = true)]
public class ExerciseController : ControllerBase
{
    private readonly ExerciseService _exerciseService;
    private readonly WellnessDbContext _db;

    public ExerciseController(ExerciseService exerciseService, WellnessDbContext db)
    {
        _exerciseService = exerciseService;
        _db = db;
    }

    // GET: api/exercise
    [HttpGet]
    public async Task<ActionResult<IEnumerable<ExerciseRecordDto>>> GetExercises()
    {
        if (!_exerciseService.IsConfigured)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        var profileId = User.ProfileId();

        var records = await _exerciseService.GetExercisesAsync(profileId);

        return Ok(records);
    }

    // GET: api/exercise/1
    [HttpGet("{id:int}")]
    public async Task<ActionResult<ExerciseRecordDto>> GetExercise(int id)
    {
        if (!_exerciseService.IsConfigured)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        var profileId = User.ProfileId();

        var record = await _exerciseService.GetExerciseByIdAsync(id, profileId);

        if (record == null)
        {
            return NotFound();
        }

        return Ok(record);
    }

    // POST: api/exercise
    [HttpPost]
    public async Task<ActionResult<ExerciseRecordDto>> CreateExercise(
        ExerciseCreateRequest request, CancellationToken ct)
    {
        if (!_exerciseService.IsConfigured)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        var profileId = User.ProfileId();
        await using var transaction = await _db.Database.BeginTransactionAsync(ct);
        await _db.LockProfileAsync(profileId, ct);

        if (await _exerciseService.ExceedsDailyLimitAsync(
                profileId,
                request.Date!.Value,
                request.ExerciseMinutes))
        {
            return BadRequest(new
            {
                code = "daily_exercise_limit",
                message = "Daily exercise duration cannot exceed 1440 minutes."
            });
        }

        var created = await _exerciseService.CreateExerciseAsync(profileId, request);
        await transaction.CommitAsync(ct);

        return CreatedAtAction(
            nameof(GetExercise),
            new { id = created.Id },
            created);
    }

    // PUT: api/exercise/1
    [HttpPut("{id:int}")]
    public async Task<IActionResult> UpdateExercise(
        int id,
        ExerciseUpdateRequest request, CancellationToken ct)
    {
        if (!_exerciseService.IsConfigured)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        var profileId = User.ProfileId();
        await using var transaction = await _db.Database.BeginTransactionAsync(ct);
        await _db.LockProfileAsync(profileId, ct);

        if (await _exerciseService.ExceedsDailyLimitAsync(
                profileId,
                request.Date!.Value,
                request.ExerciseMinutes,
                id))
        {
            return BadRequest(new
            {
                code = "daily_exercise_limit",
                message = "Daily exercise duration cannot exceed 1440 minutes."
            });
        }

        var updated = await _exerciseService.UpdateExerciseAsync(
            id, profileId, request);

        if (updated == null)
        {
            return NotFound();
        }

        await transaction.CommitAsync(ct);
        return Ok(updated);
    }

    // DELETE: api/exercise/1
    [HttpDelete("{id:int}")]
    public async Task<IActionResult> DeleteExercise(int id)
    {
        if (!_exerciseService.IsConfigured)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        var profileId = User.ProfileId();

        var deleted = await _exerciseService.DeleteExerciseAsync(
            id, profileId);

        if (!deleted)
        {
            return NotFound();
        }

        return NoContent();
    }
}
