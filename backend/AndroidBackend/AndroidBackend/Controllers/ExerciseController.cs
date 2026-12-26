// Author: f11620196-cell
using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

[ApiController]
[Route("api/[controller]")]
[ResponseCache(NoStore = true)]
public class ExerciseController : ControllerBase
{
    private readonly ExerciseService _exerciseService;

    public ExerciseController(ExerciseService exerciseService)
    {
        _exerciseService = exerciseService;
    }

    // GET: api/exercise
    [HttpGet]
    public async Task<ActionResult<IEnumerable<ExerciseRecordDto>>> GetExercises()
    {
        var profileId = User.ProfileId();

        var records = await _exerciseService.GetExercisesAsync(profileId);

        return Ok(records);
    }

    // GET: api/exercise/1
    [HttpGet("{id:int}")]
    public async Task<ActionResult<ExerciseRecordDto>> GetExercise(int id)
    {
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
    ExerciseCreateRequest request)
    {

        var profileId = User.ProfileId();

        var created = await _exerciseService.CreateExerciseAsync(profileId, request);

        return CreatedAtAction(
            nameof(GetExercise),
            new { id = created.Id },
            created);
    }

    // PUT: api/exercise/1
    [HttpPut("{id:int}")]
    public async Task<IActionResult> UpdateExercise(
    int id, ExerciseUpdateRequest request)
    {

        var profileId = User.ProfileId();

        var updated = await _exerciseService.UpdateExerciseAsync(
    id, profileId, request);

        if (updated == null)
        {
            return NotFound();
        }

        return Ok(updated);
    }

    // DELETE: api/exercise/1
    [HttpDelete("{id:int}")]
    public async Task<IActionResult> DeleteExercise(int id)
    {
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
