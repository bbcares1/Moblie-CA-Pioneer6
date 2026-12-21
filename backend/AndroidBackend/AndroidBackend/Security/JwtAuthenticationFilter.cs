using System.Security.Claims;
using System.Text;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.Authorization;
using Microsoft.IdentityModel.Tokens;
using AndroidBackend.Services;

namespace AndroidBackend.Security;

public static class JwtAuthenticationFilter  // Author: Ryan
{
    public static void AddWellnessJwt(this IServiceCollection services, string secret,
        IJwtSessions sessions, int lifetimeSeconds = 1800)
    {
        if (string.IsNullOrWhiteSpace(secret) || Encoding.UTF8.GetByteCount(secret) < 32)
            throw new InvalidOperationException("Set JWT_SECRET to at least 32 random bytes.");
        if (lifetimeSeconds <= 0) throw new ArgumentOutOfRangeException(nameof(lifetimeSeconds));

        var key = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(secret));
        var lifetime = TimeSpan.FromSeconds(lifetimeSeconds);
        services.AddSingleton(new JwtService(key, lifetime, sessions));

        services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme).AddJwtBearer(options =>
        {
            options.MapInboundClaims = false;
            options.IncludeErrorDetails = false;
            options.TokenValidationParameters = new TokenValidationParameters
            {
                ValidateIssuerSigningKey = true,
                IssuerSigningKey = key,
                ValidAlgorithms = [SecurityAlgorithms.HmacSha256],
                ValidateIssuer = true,
                ValidIssuer = JwtService.Issuer,
                ValidateAudience = true,
                ValidAudience = JwtService.Audience,
                ValidateLifetime = true,
                RequireExpirationTime = true,
                ClockSkew = TimeSpan.Zero,
                NameClaimType = "sub",
                RoleClaimType = "role"
            };
            options.Events.OnTokenValidated = async context =>
            {
                var user = context.Principal!;
                var id = user.FindFirstValue("jti");
                if (string.IsNullOrWhiteSpace(id) || string.IsNullOrWhiteSpace(user.Identity?.Name) ||
                    string.IsNullOrWhiteSpace(user.FindFirstValue("role")) ||
                    !int.TryParse(user.FindFirstValue("profileId"), out var owner) || owner <= 0 ||
                    !await sessions.IsActive(id, owner))
                    context.Fail("Invalid session.");
            };
        });

        services.AddAuthorization(options =>
            options.FallbackPolicy = new AuthorizationPolicyBuilder().RequireAuthenticatedUser().Build());
    }

    public static int ProfileId(this ClaimsPrincipal user)
    {
        return int.Parse(user.FindFirstValue("profileId")!);
    }
}
