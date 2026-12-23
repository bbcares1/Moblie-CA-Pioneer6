using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

public class AuthService
{
    private readonly WellnessDbContext _context;
    private readonly IPasswordHasher<User> _passwordHasher;

    public AuthService(
        WellnessDbContext context,
        IPasswordHasher<User> passwordHasher)
    {
        _context = context;
        _passwordHasher = passwordHasher;
    }

    public async Task<LoginResponse?> LoginAsync(LoginRequest request)
    {
        // Normalize account number
        var accountNumber = request.AccountNumber.Trim().ToUpperInvariant();

        // Find user from MySQL
        var user = await _context.Users
            .FirstOrDefaultAsync(u => u.AccountNumber == accountNumber);

        // Check whether user exists
        if (user == null)
        {
            return null;
        }

        // Verify password
        var result = _passwordHasher.VerifyHashedPassword(
            user,
            user.PasswordHash,
            request.Password
        );

        if (result == PasswordVerificationResult.Failed)
        {
            return null;
        }

        // Return login information
        return new LoginResponse
        {
            Success = true,
            Message = "Login successful",
            UserId = user.UserId,
            AccountNumber = user.AccountNumber
        };
    }
}
