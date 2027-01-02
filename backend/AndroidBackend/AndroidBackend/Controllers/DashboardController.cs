using System.ComponentModel.DataAnnotations;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.ModelBinding;

namespace AndroidBackend.Controllers;

// Author: bbcares1
[Authorize, ApiController, Route("api/dashboard")]
[ResponseCache(NoStore = true)]
public sealed class DashboardController(DailySummaryService summaries) : ControllerBase
{
    [HttpGet("today")]
    public async Task<ActionResult<DailySummary>> Today(
        [FromQuery, BindRequired, Range(-840, 840)] int offsetMinutes, CancellationToken ct)
    {
        try
        {
            var period = await summaries.LoadAsync(User.ProfileId(), offsetMinutes, 1, ct);
            if (period.Days != null) return Ok(period.Days[0]);
        }
        catch (System.Data.Common.DbException)
        {
            return Problem(statusCode: 503, title: "Saved records are unavailable.");
        }
        return Problem(statusCode: 503, title: "Database connection is not configured.");
    }
}
