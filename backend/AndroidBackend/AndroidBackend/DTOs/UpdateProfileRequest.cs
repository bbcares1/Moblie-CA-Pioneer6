using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

// Author: Tai Yu Ko
public sealed class UpdateProfileRequest
{
    [StringLength(100)]
    public string? DisplayName { get; set; }

    [Range(typeof(decimal), "50", "300")]
    public decimal? HeightCm { get; set; }

    [Range(typeof(decimal), "1", "500")]
    public decimal? WeightKg { get; set; }
}