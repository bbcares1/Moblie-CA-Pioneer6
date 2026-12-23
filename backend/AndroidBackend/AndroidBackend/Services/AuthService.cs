using Microsoft.AspNetCore.Identity;
using System.Security.Cryptography;

namespace AndroidBackend.Services;

public class AuthService  // Author: Ryan
{
    private record Profile(int Id, string Username, string Role);  // Author: Ryan
    private readonly Dictionary<string, Profile> profiles = new();
    private readonly Dictionary<int, string> passwords = new();
    private readonly PasswordHasher<Profile> hasher = new();

    public AuthService(bool useTestAccounts)
    {
        if (!useTestAccounts) return;

        Console.WriteLine("Local test accounts (new passwords each run)");
        AddProfile(new Profile(1, "student1", "USER"));
        AddProfile(new Profile(2, "student2", "USER"));
        AddProfile(new Profile(3, "admin", "ADMIN"));
    }

    private void AddProfile(Profile profile)
    {
        var password = RandomNumberGenerator.GetInt32(10000000, 100000000).ToString();
        profiles.Add(profile.Username, profile);
        passwords.Add(profile.Id, hasher.HashPassword(profile, password));
        Console.WriteLine($"  {profile.Username}  {password}");
    }

    public async Task<string?> Login(string username, string password, JwtService jwtService)
    {
        if (!profiles.TryGetValue(username, out var profile)) return null;
        var result = hasher.VerifyHashedPassword(profile, passwords[profile.Id], password);
        if (result == PasswordVerificationResult.Failed) return null;
        return await jwtService.GenerateToken(profile.Id, profile.Username, profile.Role);
    }
}
