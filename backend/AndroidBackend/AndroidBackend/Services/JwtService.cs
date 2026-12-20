using System.IdentityModel.Tokens.Jwt;                                                        // Ryan | Create a signed JWT using the standard .NET library.
using System.Security.Claims;                                                                 // A claim is one fact supplied by the server.
using Microsoft.IdentityModel.Tokens;                                                         // Signing key and supported algorithms.
using AndroidBackend.Security;                                                                // Store the session identifier for logout.

namespace AndroidBackend.Services;                                                            // Matches the workshop service layer.

public class JwtService(SymmetricSecurityKey key, TimeSpan lifetime, IJwtSessions sessions)   // Ryan | Issue and revoke tokens after login.
{                                                                                             // Only the API has access to the signing key.
    public const string Issuer = "WellnessApi";                                               // Who issued this token?
    public const string Audience = "WellnessApp";                                             // Which client is it for?

    public async Task<string> GenerateToken(int profileId, string username, string role)      // Pass trusted values from the profile lookup.
    {                                                                                         // The caller has already checked the password.
        var now = DateTime.UtcNow;                                                            // Use the same instant for both time claims.
        var expires = now.Add(lifetime);                                                      // The workshop default is 30 minutes.
        var id = Guid.NewGuid().ToString("N");                                                // Give each login its own session.
        var claims = new Claim[]                                                              // Keep passwords and wellness data out of the token.
        {                                                                                     // Retain the workshop subject and role.
            new("sub", username),                                                             // Username from the authenticated profile.
            new("role", role),                                                                // Assigned by the server.
            new("profileId", profileId.ToString()),                                           // Stable owner for record and chat queries.
            new("jti", id),                                                                   // Token ID used to revoke just this login.
            new("iat", EpochTime.GetIntDate(now).ToString(), ClaimValueTypes.Integer64)       // Issued at, in Unix seconds.
        };                                                                                    // End of claims.

        var signing = new SigningCredentials(key, SecurityAlgorithms.HmacSha256);             // Same HMAC approach as the Java workshop.
        var token = new JwtSecurityToken(Issuer, Audience, claims, now, expires, signing);    // Include valid-from and expiry.
        var text = new JwtSecurityTokenHandler().WriteToken(token);                           // Let the library sign and encode the token.
        await sessions.Add(id, profileId, expires);                                           // Register the ID before returning a usable token.
        return text;                                                                          // LoginController wraps it in LoginResponse.
    }                                                                                         // End of GenerateToken.

    public Task Logout(ClaimsPrincipal user)                                                  // Called only after JWT validation.
    {                                                                                         // A second device keeps its own session.
        return sessions.Remove(user.FindFirstValue("jti")!);                                  // Revoke the token used for this request.
    }                                                                                         // End of Logout.
}                                                                                             // End of JwtService.
