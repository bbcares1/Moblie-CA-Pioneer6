using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

// Author: Junie
[ApiController]
[DailySleepLimit]
[Authorize]
[Route("api/log-record")]
public class LogRecordController(LogRecordService service) : ControllerBase
{
    [HttpPost]
    public async Task<IActionResult> Create(
        LogRecordRequest data,
        CancellationToken ct)
    {
        if (!service.IsConfigured)
        {
            return Problem(
                statusCode: 503,
                title: "Database connection is not configured."
            );
        }

        var saved = await service.SaveAsync(
            User.ProfileId(),
            data,
            ct
        );

        if (!saved)
        {
            return BadRequest(new
            {
                code = "daily_exercise_limit",
                message = "Daily exercise duration cannot exceed 1440 minutes."
            });
        }

        return NoContent();
    }
}
