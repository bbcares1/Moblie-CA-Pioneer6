using AndroidBackend.DTOs;
using AndroidBackend.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace AndroidBackend.Controllers;

[ResponseCache(NoStore = true)]
[ApiController, Route("api/auth")]
public class LoginController(AuthService authService, JwtService jwtService) : ControllerBase  // Authors: Owen and Ryan
{
    [AllowAnonymous, HttpPost("login"), HttpPost("~/api/account/login")]
    public async Task<IActionResult> Login([FromBody] LoginRequest request)
    {
        if (string.IsNullOrWhiteSpace(request.AccountNumber))
            request.AccountNumber = request.Username;
        if (string.IsNullOrWhiteSpace(request.AccountNumber))
            return BadRequest("Enter an account number.");

        if (!authService.IsConfigured)
            return Problem(statusCode: 503, title: "Database connection is not configured.");

        var result = await authService.LoginAsync(request);
        if (result == null)
        {
            return Unauthorized(new LoginResponse
            {
                Success = false,
                Message = "Invalid account number or password"
            });
        }

        return Ok(result);
    }

    [AllowAnonymous, HttpPost("~/api/account/register")]
    public async Task<IActionResult> Register([FromBody] RegisterRequest request)
    {
        if (!authService.CanRegister)
            return Problem(statusCode: 503, title: "Registration requires a database.");

        if (!await authService.RegisterAsync(request))
            return Conflict(new { message = "Account number already in use." });

        return StatusCode(StatusCodes.Status201Created);
    }

    [Authorize, HttpPost("logout")]
    public async Task<IActionResult> Logout()
    {
        await jwtService.Logout(User);
        return NoContent();
    }
}
