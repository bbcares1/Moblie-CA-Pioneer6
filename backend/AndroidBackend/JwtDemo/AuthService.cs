using Microsoft.AspNetCore.Identity;                                                            // Ryan | Standard password verification for temporary accounts.
using System.Security.Cryptography;                                                             // Generate different demo passwords on every run.
using AndroidBackend.Services;                                                                  // The reusable JWT feature.

namespace JwtDemo;                                                                              // Member 1 supplies the real credential check later.

public class AuthService                                                                        // Ryan | Matches the lecturer's profile lookup followed by GenerateToken.
{                                                                                               // This test fixture runs only in the standalone demo host.
    private record Profile(int Id, string Username, string Role);                               // Ryan | A minimal stand-in for a verified profile.
    private readonly Dictionary<string, Profile> profiles = new();                              // Usernames map to identities controlled by the server.
    private readonly Dictionary<int, string> passwords = new();                                 // Only hashes are retained after setup.
    private readonly PasswordHasher<Profile> hasher = new();                                    // Use the .NET password hasher.

    public AuthService()                                                                        // Create disposable credentials until the login feature exists.
    {                                                                                           // Print only local demo passwords, never JWTs or the signing key.
        Console.WriteLine("Local test accounts (new passwords each run)");                      // Use this terminal for the Android or web demo.
        AddProfile(new Profile(1, "student1", "USER"));                                         // First account.
        AddProfile(new Profile(2, "student2", "USER"));                                         // Prove that the owner changes on account switch.
        AddProfile(new Profile(3, "admin", "ADMIN"));                                           // Demonstrate role-based access.
    }                                                                                           // End of setup.

    private void AddProfile(Profile profile)                                                    // Seed a demo account without committing credentials.
    {                                                                                           // Use a short, temporary password for typing on the emulator.
        var password = RandomNumberGenerator.GetInt32(10000000, 100000000).ToString();          // Local demonstration only.
        profiles.Add(profile.Username, profile);                                                // The client cannot assign itself a role.
        passwords.Add(profile.Id, hasher.HashPassword(profile, password));                      // Store a salted hash.
        Console.WriteLine($"  {profile.Username}  {password}");                                 // Display once in the local terminal.
    }                                                                                           // End of AddProfile.

    public async Task<string?> Login(string username, string password, JwtService jwtService)   // Member 1 replaces this method.
    {                                                                                           // The request contains two fields only.
        if (!profiles.TryGetValue(username, out var profile)) return null;                      // Unknown username.
        var result = hasher.VerifyHashedPassword(profile, passwords[profile.Id], password);     // Verify credentials on the server.
        if (result == PasswordVerificationResult.Failed) return null;                           // Reject invalid passwords.
        return await jwtService.GenerateToken(profile.Id, profile.Username, profile.Role);      // Ryan's handoff to the real backend.
    }                                                                                           // End of Login.
}                                                                                               // End of the temporary AuthService.
