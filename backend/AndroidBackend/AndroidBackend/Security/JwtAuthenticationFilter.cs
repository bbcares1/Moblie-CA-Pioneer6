using System.Security.Claims;                                                                                // Ryan | Access the identity verified for this request.
using System.Text;                                                                                           // Convert the shared server secret to bytes.
using Microsoft.AspNetCore.Authentication.JwtBearer;                                                         // ASP.NET Core parses Authorization and validates the token.
using Microsoft.AspNetCore.Authorization;                                                                    // Protect every endpoint by default.
using Microsoft.IdentityModel.Tokens;                                                                        // Signature, issuer, audience and lifetime settings.
using AndroidBackend.Services;                                                                               // Use the same settings as the issuer.

namespace AndroidBackend.Security;                                                                           // Equivalent to the workshop security package.

public static class JwtAuthenticationFilter                                                                  // Ryan | Register the built-in bearer handler instead of parsing JWTs manually.
{                                                                                                            // Called once from Program.cs.
    public static void AddWellnessJwt(this IServiceCollection services, string secret,                       // Use one secret throughout this API.
        IJwtSessions sessions, int lifetimeSeconds = 1800)                                                   // Allow a short expiry for integration tests.
    {                                                                                                        // Register services for this application.
        if (string.IsNullOrWhiteSpace(secret) || Encoding.UTF8.GetByteCount(secret) < 32)                    // Reject missing and short keys at startup.
            throw new InvalidOperationException("Set JWT_SECRET to at least 32 random bytes.");              // Never include the key in errors.
        if (lifetimeSeconds <= 0) throw new ArgumentOutOfRangeException(nameof(lifetimeSeconds));            // Require a future expiry.

        var key = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(secret));                                  // Signing and validation happen on the same backend.
        var lifetime = TimeSpan.FromSeconds(lifetimeSeconds);                                                // Convert the configured lifetime once.
        services.AddSingleton(new JwtService(key, lifetime, sessions));                                      // Inject into the login and logout handlers.

        services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme).AddJwtBearer(options =>           // Read Authorization: Bearer <token>.
        {                                                                                                    // Let the framework reject invalid requests before controller actions run.
            options.MapInboundClaims = false;                                                                // Preserve sub, role, profileId and jti.
            options.IncludeErrorDetails = false;                                                             // Return a generic 401 to the client.
            options.TokenValidationParameters = new TokenValidationParameters                                // Accept only the tokens this API issues.
            {                                                                                                // Validate all security properties before looking up the session.
                ValidateIssuerSigningKey = true,                                                             // Require the configured signing key.
                IssuerSigningKey = key,                                                                      // The secret stays on the server.
                ValidAlgorithms = [SecurityAlgorithms.HmacSha256],                                           // Match JwtService.
                ValidateIssuer = true,                                                                       // Check who issued the JWT.
                ValidIssuer = JwtService.Issuer,                                                             // Wellness backend.
                ValidateAudience = true,                                                                     // Check its intended audience.
                ValidAudience = JwtService.Audience,                                                         // Wellness client.
                ValidateLifetime = true,                                                                     // Check both start and end times.
                RequireExpirationTime = true,                                                                // Reject tokens without an expiry.
                ClockSkew = TimeSpan.Zero,                                                                   // Expire exactly at the stated time.
                NameClaimType = "sub",                                                                       // Expose the username as User.Identity.Name.
                RoleClaimType = "role"                                                                       // Support role checks through Authorize.
            };                                                                                               // End of token validation options.
            options.Events.OnTokenValidated = async context =>                                               // Run only after the JWT passes validation.
            {                                                                                                // Check the application-specific claims and active session.
                var user = context.Principal!;                                                               // Read only claims from the verified token.
                var id = user.FindFirstValue("jti");                                                         // Session issued during login.
                if (string.IsNullOrWhiteSpace(id) || string.IsNullOrWhiteSpace(user.Identity?.Name) ||       // Require an identity.
                    string.IsNullOrWhiteSpace(user.FindFirstValue("role")) ||                                // Require a server-assigned role.
                    !int.TryParse(user.FindFirstValue("profileId"), out var owner) || owner <= 0 ||          // Require a valid owner.
                    !await sessions.IsActive(id, owner))                                                     // Reject a revoked session.
                    context.Fail("Invalid session.");                                                        // Return 401 before the action runs.
            };                                                                                               // End of the session check.
        });                                                                                                  // End of the bearer configuration.

        services.AddAuthorization(options =>                                                                 // New controllers inherit protection automatically.
            options.FallbackPolicy = new AuthorizationPolicyBuilder().RequireAuthenticatedUser().Build());   // Public routes need AllowAnonymous.
    }                                                                                                        // End of AddWellnessJwt.

    public static int ProfileId(this ClaimsPrincipal user)                                                   // Teammates use User.ProfileId() inside protected actions.
    {                                                                                                        // The bearer handler already verified this claim.
        return int.Parse(user.FindFirstValue("profileId")!);                                                 // Scope each database query to this owner.
    }                                                                                                        // End of ProfileId.
}                                                                                                            // End of JwtAuthenticationFilter.
