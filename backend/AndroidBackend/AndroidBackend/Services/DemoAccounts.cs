using AndroidBackend.Data;
using AndroidBackend.Models;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using System.Security.Cryptography;

namespace AndroidBackend.Services;

// Author: Ryan
public class DemoAccounts
{
    private readonly Dictionary<string, User> profiles = new(StringComparer.OrdinalIgnoreCase);

    public DemoAccounts()
    {
        Console.WriteLine("Local test accounts (new passwords each run)");
        AddProfile(1, "student1");
        AddProfile(2, "student2");
        AddProfile(3, "admin");
    }

    public User? Find(string accountNumber) => profiles.GetValueOrDefault(accountNumber);

    private void AddProfile(int id, string username)
    {
        var (user, password) = CreateUser(username);
        user.UserId = id;
        profiles.Add(username, user);
        Console.WriteLine($"  {username}  {password}");
    }

    private static (User, string) CreateUser(string username)
    {
        var password = RandomNumberGenerator.GetInt32(10000000, 100000000).ToString();
        var user = new User
        {
            AccountNumber = username,
            CreatedAt = DateTime.UtcNow,
            UpdatedAt = DateTime.UtcNow
        };
        user.PasswordHash = new PasswordHasher<User>().HashPassword(user, password);
        return (user, password);
    }

    public static async Task SeedTestUsers(WellnessDbContext db)
    {
        if (await db.Users.AnyAsync())
            throw new InvalidOperationException("Use an empty development database.");

        var (first, firstPassword) = CreateUser("STUDENT1");
        var (second, secondPassword) = CreateUser("STUDENT2");
        db.Users.AddRange(first, second);
        await db.SaveChangesAsync();
        Console.WriteLine($"  STUDENT1  {firstPassword}");
        Console.WriteLine($"  STUDENT2  {secondPassword}");
    }
}
