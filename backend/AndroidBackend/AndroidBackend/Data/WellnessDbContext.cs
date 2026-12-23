using Microsoft.EntityFrameworkCore;

namespace AndroidBackend.Data;

public class WellnessDbContext(DbContextOptions<WellnessDbContext> options) : DbContext(options)
{
}
