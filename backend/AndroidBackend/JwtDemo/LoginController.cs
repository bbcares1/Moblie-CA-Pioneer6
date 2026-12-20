using Microsoft.AspNetCore.Authorization;                                                       // Ryan | Login is public, logout requires a valid session.
using Microsoft.AspNetCore.Mvc;                                                                 // Map JSON to typed requests.
using AndroidBackend.Services;                                                                  // Token issuer and revocation.

namespace JwtDemo;                                                                              // Temporary equivalent of the workshop LoginController.

[ApiController, Route("api/auth")]                                                              // Keep the workshop login URL.
public class LoginController(AuthService authService, JwtService jwtService) : ControllerBase   // Ryan | Replace with Member 1's controller.
{                                                                                               // No role or profile ID comes from the login form.
    public record LoginRequest(string Username, string Password);                               // Ryan | Matches Android LoginRequest.
    public record LoginResponse(string Token);                                                  // Ryan | Serialised as {"token":"..."}.

    [AllowAnonymous, HttpPost("login")]                                                         // The only public API action.
    public async Task<IActionResult> Login(LoginRequest request)                                // Called by MainActivity or the browser.
    {                                                                                           // Delegate credential verification to Member 1's temporary stand-in.
        var token = await authService.Login(request.Username, request.Password, jwtService);    // Returns null for invalid credentials.
        if (token == null) return Unauthorized();                                               // HTTP 401 without disclosing the failing field.
        return Ok(new LoginResponse(token));                                                    // HTTP 200 with the signed token.
    }                                                                                           // End of Login.

    [Authorize, HttpPost("logout")]                                                             // A valid session identifies the token to revoke.
    public async Task<IActionResult> Logout()                                                   // Both clients sign out through this endpoint.
    {                                                                                           // Do not accept an ID from the request body.
        await jwtService.Logout(User);                                                          // Remove the current jti from the session store.
        return NoContent();                                                                     // HTTP 204 tells the client to clear local storage.
    }                                                                                           // End of Logout.
}                                                                                               // End of LoginController.
