using System.ComponentModel.DataAnnotations;

namespace AndroidBackend.DTOs;

// Author: Junie
public record MealRequest : IValidatableObject
{
    private const int MaxPhotoBytes = 2 * 1024 * 1024;

    [Required]
    public DateOnly? Date { get; init; }

    [StringLength(100)]
    public string? Name { get; init; }

    [Required, Range(1, 99999)]
    public int? Calories { get; init; }

    [AllowedValues(null, "Breakfast", "Lunch", "Dinner", "Snack")]
    public string? MealType { get; init; }

    [StringLength(500)]
    public string? Notes { get; init; }

    // Base64 in JSON. Optional JPEG or PNG.
    [MaxLength(MaxPhotoBytes)]
    public byte[]? Photo { get; init; }

    internal string? CleanName => string.IsNullOrWhiteSpace(Name) ? null : Name.Trim();
    internal string? CleanNotes => string.IsNullOrWhiteSpace(Notes) ? null : Notes.Trim();

    public IEnumerable<ValidationResult> Validate(ValidationContext validationContext)
    {
        if (Photo != null && PhotoType(Photo) == null)
            yield return new ValidationResult("The photo must be a JPEG or PNG image.", [nameof(Photo)]);
    }

    internal static string? PhotoType(ReadOnlySpan<byte> photo)
    {
        if (photo.StartsWith((ReadOnlySpan<byte>)[0xFF, 0xD8, 0xFF])) return "image/jpeg";
        if (photo.StartsWith((ReadOnlySpan<byte>)[0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A])) return "image/png";
        return null;
    }
}