using AndroidBackend.DTOs;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

// Author: Jia
[ApiController]
[Route("api")]
public sealed class UpdateController : ControllerBase
{
    [HttpPut("records/sleep/{id:int:min(1)}")]
    public Task<IActionResult> Sleep(int id, UpdateSleepRequest data, CancellationToken ct) =>
        Apply((service, owner) => service.UpdateSleepAsync(id, owner, data, ct));

    [HttpPut("records/exercise/{id:int:min(1)}")]
    public Task<IActionResult> Exercise(int id, UpdateExerciseRequest data, CancellationToken ct) =>
        Apply((service, owner) => service.UpdateExerciseAsync(id, owner, data, ct));

    [HttpPut("meals/{id:int:min(1)}")]
    public Task<IActionResult> Meal(int id, UpdateMealRequest data, CancellationToken ct) =>
        Apply((service, owner) => service.UpdateMealAsync(id, owner, data, ct));

    private async Task<IActionResult> Apply(Func<UpdateService, int, Task<int>> update)
    {
        var identity = User.Identities.FirstOrDefault(i => i.IsAuthenticated);
        if (!int.TryParse(identity?.FindFirst("profileId")?.Value, out var owner) || owner <= 0)
            return Unauthorized();

        var service = HttpContext.RequestServices.GetService<UpdateService>();
        if (service is null)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        return await update(service, owner) == 1 ? NoContent() : NotFound();
    }
}
