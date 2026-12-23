using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using AndroidBackend.Services;

namespace AndroidBackend.Controllers;

[ResponseCache(NoStore = true)]
[ApiController, Route("api/auth")]
public class LoginController(AuthService authService, JwtService jwtService) : ControllerBase  // Author: Ryan
{
    public record LoginRequest(string Username, string Password);  // Author: Ryan
    public record LoginResponse(string Token);  // Author: Ryan

    [AllowAnonymous, HttpPost("login")]
    public async Task<IActionResult> Login(LoginRequest request)
    {
        var token = await authService.Login(request.Username, request.Password, jwtService);
        if (token == null) return Unauthorized();
        return Ok(new LoginResponse(token));
    }

    [Authorize, HttpPost("logout")]
    public async Task<IActionResult> Logout()
    {
        await jwtService.Logout(User);
        return NoContent();
    }
}
