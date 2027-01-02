using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

// Author: Jia
[ApiController]
[Authorize]
[Route("api")]
public sealed class UpdateController(UpdateService service) : ControllerBase
{
    // PUT: api/meals/1
    [HttpPut("meals/{id:int:min(1)}")]
    public Task<IActionResult> Meal(
        int id,
        UpdateMealRequest data,
        CancellationToken ct) =>
        Apply(owner => service.UpdateMealAsync(id, owner, data, ct));

    private async Task<IActionResult> Apply(Func<int, Task<int>> update)
    {
        if (!service.IsConfigured)
            return Problem(
                statusCode: 503,
                title: "Database connection is not configured.");

        return await update(User.ProfileId()) == 1
            ? NoContent()
            : NotFound();
    }
}
