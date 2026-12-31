
using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Security;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

// Author: Tai Yu Ko
[ApiController]
[Authorize]
[Route("api/profile")]
public class ProfileController(
    ProfileService profileService,
    WellnessDbContext db) : ControllerBase
{
    // GET /api/profile/me
    [HttpGet("me")]
    public async Task<ActionResult<ProfileDto>> GetProfile()
    {
        if (!db.IsConfigured)
            return Problem(
                statusCode: 503,
                title: "Database is not configured.");

        int userId = User.ProfileId();

        var profile = await profileService.GetProfileAsync(userId);

        if (profile == null)
            return NotFound("Profile has not been created.");

        return Ok(profile);
    }

    // PUT /api/profile/me
    [HttpPut("me")]
    public async Task<ActionResult<ProfileDto>> UpdateProfile(
        [FromBody] UpdateProfileRequest request)
    {
        if (!db.IsConfigured)
            return Problem(
                statusCode: 503,
                title: "Database is not configured.");

        int userId = User.ProfileId();

        var profile = await profileService.SaveProfileAsync(
            userId, request);

        return Ok(profile);
    }
}
