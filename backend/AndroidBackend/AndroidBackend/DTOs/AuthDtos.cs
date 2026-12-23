using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

public sealed class LoginRequest {
    [Required]
    [MaxLength(20)]
    public string AccountNumber { get; set; } = string.Empty;

    [Required]
    public string Password { get; set; } = string.Empty;
}
public sealed class LoginResponse {
    public bool Success { get; set; }

    public string Message { get; set; } = string.Empty;

    public int UserId { get; set; }

    public string AccountNumber { get; set; } = string.Empty;
}
public sealed class LogoutRequest { }
public sealed class RefreshTokenRequest { }
public sealed class RefreshTokenResponse { }
