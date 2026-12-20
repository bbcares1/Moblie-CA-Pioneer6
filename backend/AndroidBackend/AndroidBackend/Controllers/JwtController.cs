using Microsoft.AspNetCore.Authorization;                                        // Ryan | Demonstrate both authentication and role checks.
using Microsoft.AspNetCore.Mvc;                                                  // Provide test endpoints for the two clients.
using System.Security.Claims;                                                    // Read claims only after verification.
using AndroidBackend.Security;                                                   // Shared ProfileId helper for all group members.

namespace AndroidBackend.Controllers;                                            // Authenticated identity for the app.

[ApiController, Route("api/auth")]                                               // Group the identity endpoint with login.
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]           // Avoid caching private identity data.
public class JwtController : ControllerBase                                      // Ryan | Equivalent of the workshop ProductController.
{                                                                                // Default protection also applies when Authorize is omitted.
    [HttpGet("me")]                                                              // Prove the fallback policy protects new actions.
    public IActionResult Me()                                                    // The client sends only the bearer token.
    {                                                                            // Return safe identity details for display.
        long expiry = long.Parse(User.FindFirstValue("exp")!);                   // Expiry is a Unix timestamp.
        return Ok(new                                                            // Never return the raw token here.
        {                                                                        // Return the authenticated profile to ProtectedActivity.
            profileId = User.ProfileId(),                                        // Stable owner used by CRUD and AI.
            username = User.Identity!.Name,                                      // Username from sub.
            role = User.FindFirstValue("role"),                                  // Server-assigned role.
            expiresAt = DateTimeOffset.FromUnixTimeSeconds(expiry).UtcDateTime   // UTC instant for the client's local clock.
        });                                                                      // HTTP 200.
    }                                                                            // End of Me.

    [Authorize(Roles = "ADMIN"), HttpGet("admin")]                               // A valid USER session receives 403 here.
    public IActionResult Admin()                                                 // Harmless permission check.
    {                                                                            // Verify a server-side permission without modifying records.
        return Ok(new { message = "Admin access confirmed." });                  // HTTP 200 for ADMIN.
    }                                                                            // End of Admin.
}                                                                                // End of JwtController.
