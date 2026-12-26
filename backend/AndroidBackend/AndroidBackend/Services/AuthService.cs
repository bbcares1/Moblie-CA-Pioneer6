using AndroidBackend.Data;
using AndroidBackend.DTOs;
using AndroidBackend.Models;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Services;

// Authors: Owen and Ryan
public class AuthService
{
    private readonly WellnessDbContext _context;
    private readonly IPasswordHasher<User> _passwordHasher;

    private readonly DemoAccounts? _demo;
    private readonly JwtService _jwtService;
    public bool IsConfigured => _demo != null || _context.IsConfigured;

    public AuthService(
        WellnessDbContext context,
        IPasswordHasher<User> passwordHasher,
        JwtService jwtService,
        DemoAccounts? demo = null)
    {
        _context = context;
        _passwordHasher = passwordHasher;
        _jwtService = jwtService;
        _demo = demo;
    }

    public bool CanRegister => _demo == null && _context.IsConfigured;

    public async Task<bool> RegisterAsync(RegisterRequest request)
    {
        var account = request.AccountNumber.Trim().ToUpperInvariant();
        if (await _context.Users.AnyAsync(u => u.AccountNumber == account))
            return false;

        var now = DateTime.UtcNow;
        var user = new User
        {
            AccountNumber = account,
            FirstName = request.FirstName.Trim(),
            LastName = request.LastName.Trim(),
            CreatedAt = now,
            UpdatedAt = now
        };
        user.PasswordHash = _passwordHasher.HashPassword(user, request.Password);
        _context.Users.Add(user);
        try
        {
            await _context.SaveChangesAsync();
            return true;
        }
        catch (DbUpdateException ex) when (ex.InnerException is MySql.Data.MySqlClient.MySqlException { Number: 1062 })
        {
            // Only report a conflict if another registration claimed this account.
            if (await _context.Users.AnyAsync(u => u.AccountNumber == account))
                return false;
            throw;
        }
    }

    public async Task<LoginResponse?> LoginAsync(LoginRequest request)
    {
        // Normalize account number
        var accountNumber = request.AccountNumber.Trim().ToUpperInvariant();

        var user = _demo == null
            ? await _context.Users.FirstOrDefaultAsync(u => u.AccountNumber == accountNumber)
            : _demo.Find(accountNumber);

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

        var role = _demo != null && user.AccountNumber == "admin" ? "ADMIN" : "USER";
        var token = await _jwtService.GenerateToken(user.UserId, user.AccountNumber, role);
        return new LoginResponse
        {
            Success = true,
            Token = token,
            Message = "Login successful",
            UserId = user.UserId,
            AccountNumber = user.AccountNumber
        };
    }
}
