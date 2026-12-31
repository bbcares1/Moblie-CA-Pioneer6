using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

// Authors: Owen and Ryan
public sealed class LoginRequest {
    [MaxLength(20)]
    public string AccountNumber { get; set; } = string.Empty;

    [MaxLength(20)]
    public string Username { get; set; } = string.Empty;

    [Required]
    public string Password { get; set; } = string.Empty;
}

// Authors: Owen and Ryan
public sealed class LoginResponse {
    public string Token { get; set; } = string.Empty;
    public bool Success { get; set; }

    public string Message { get; set; } = string.Empty;

    public int UserId { get; set; }

    public string AccountNumber { get; set; } = string.Empty;
}

// Author: Owen
public sealed class RegisterRequest
{
    [Required, MaxLength(50)]
    public string FirstName { get; set; } = string.Empty;

    [Required, MaxLength(50)]
    public string LastName { get; set; } = string.Empty;

    [Required, MaxLength(20)]
    public string AccountNumber { get; set; } = string.Empty;

    [Required, StringLength(128, MinimumLength = 8)]
    public string Password { get; set; } = string.Empty;
}

// Reserved DTOs from the bbcares1 scaffold.
public sealed class LogoutRequest { }
public sealed class RefreshTokenRequest { }
public sealed class RefreshTokenResponse { }
