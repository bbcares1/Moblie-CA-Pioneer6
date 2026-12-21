using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using System.Security.Claims;
using AndroidBackend.Security;

namespace AndroidBackend.Controllers;

[ApiController, Route("api/auth")]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public class JwtController : ControllerBase  // Author: Ryan
{
    [HttpGet("me")]
    public IActionResult Me()
    {
        long expiry = long.Parse(User.FindFirstValue("exp")!);
        return Ok(new
        {
            profileId = User.ProfileId(),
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
