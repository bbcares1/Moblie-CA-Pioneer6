using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace AndroidBackend.Models;

// Author: Imran
[Table("recommendations")]
public class Recommendation
{
    [MaxLength(32)] public required string Id { get; set; }
    public int UserId { get; set; }
    [MaxLength(12)] public required string Category { get; set; }
    [MaxLength(300)] public required string Advice { get; set; }
    public DateTime SavedAtUtc { get; set; }
}
