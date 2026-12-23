using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

// Author: Jia
[ApiController]
[Route("api")]
public sealed class UpdateController(UpdateService service) : ControllerBase
{
    [HttpPut("records/sleep/{id:int:min(1)}")]
    public Task<IActionResult> Sleep(int id, UpdateSleepRequest data, CancellationToken ct) =>
        Apply(owner => service.UpdateSleepAsync(id, owner, data, ct));

    [HttpPut("records/exercise/{id:int:min(1)}")]
    public Task<IActionResult> Exercise(int id, UpdateExerciseRequest data, CancellationToken ct) =>
        Apply(owner => service.UpdateExerciseAsync(id, owner, data, ct));

    [HttpPut("meals/{id:int:min(1)}")]
    public Task<IActionResult> Meal(int id, UpdateMealRequest data, CancellationToken ct) =>
        Apply(owner => service.UpdateMealAsync(id, owner, data, ct));

    private async Task<IActionResult> Apply(Func<int, Task<int>> update)
    {
        if (!service.IsConfigured)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        return await update(User.ProfileId()) == 1 ? NoContent() : NotFound();
    }
}
