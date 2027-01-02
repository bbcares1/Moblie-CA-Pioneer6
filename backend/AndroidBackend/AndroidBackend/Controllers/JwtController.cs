using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using System.Security.Claims;
using AndroidBackend.Security;
using AndroidBackend.Data;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Controllers;

[ApiController, Route("api/auth")]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public class JwtController : ControllerBase  // Author: Ryan
{
    [HttpGet("me")]
    public async Task<IActionResult> Me([FromServices] WellnessDbContext db)
    {
        var profileId = User.ProfileId();
        var names = db.IsConfigured
            ? await db.Users.Where(u => u.UserId == profileId)
                .Select(u => new { u.FirstName, u.LastName })
                .SingleOrDefaultAsync(HttpContext.RequestAborted)
            : null;
        long expiry = long.Parse(User.FindFirstValue("exp")!);
        return Ok(new
        {
            profileId,
            firstName = names?.FirstName,
            lastName = names?.LastName,
            username = User.Identity!.Name,
            role = User.FindFirstValue("role"),
            expiresAt = DateTimeOffset.FromUnixTimeSeconds(expiry).UtcDateTime
        });
    }

    [Authorize(Roles = "ADMIN"), HttpGet("admin")]
    public IActionResult Admin()
    {
        return Ok(new { message = "Admin access confirmed." });
    }
}
