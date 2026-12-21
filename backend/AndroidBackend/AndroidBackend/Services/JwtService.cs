using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using Microsoft.IdentityModel.Tokens;
using AndroidBackend.Security;

namespace AndroidBackend.Services;

public class JwtService(SymmetricSecurityKey key, TimeSpan lifetime, IJwtSessions sessions)  // Author: Ryan
{
    public const string Issuer = "WellnessApi";
    public const string Audience = "WellnessApp";

    public async Task<string> GenerateToken(int profileId, string username, string role)
    {
        var now = DateTime.UtcNow;
        var expires = now.Add(lifetime);
        var id = Guid.NewGuid().ToString("N");
        var claims = new Claim[]
        {
            new("sub", username),
            new("role", role),
            new("profileId", profileId.ToString()),
            new("jti", id),
            new("iat", EpochTime.GetIntDate(now).ToString(), ClaimValueTypes.Integer64)
        };

        var signing = new SigningCredentials(key, SecurityAlgorithms.HmacSha256);
        var token = new JwtSecurityToken(Issuer, Audience, claims, now, expires, signing);
        var text = new JwtSecurityTokenHandler().WriteToken(token);
        await sessions.Add(id, profileId, expires);
        return text;
    }

    public Task Logout(ClaimsPrincipal user)
    {
        return sessions.Remove(user.FindFirstValue("jti")!);
    }
}
