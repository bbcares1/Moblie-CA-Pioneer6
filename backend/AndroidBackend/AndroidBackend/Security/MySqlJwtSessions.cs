using MySqlConnector;

namespace AndroidBackend.Security;

public class MySqlJwtSessions(string connectionString) : IJwtSessions  // Author: Ryan
{
    public async Task Add(string id, int profileId, DateTime expires)
    {
        await using var db = new MySqlConnection(connectionString);
        await db.OpenAsync();
        await using var cleanup = db.CreateCommand();
        cleanup.CommandText = "DELETE FROM jwt_sessions WHERE expires_utc <= UTC_TIMESTAMP() LIMIT 100";
        await cleanup.ExecuteNonQueryAsync();

        await using var cmd = db.CreateCommand();
        cmd.CommandText = "INSERT INTO jwt_sessions (jti, profile_id, expires_utc) VALUES (@id, @owner, @end)";
        cmd.Parameters.AddWithValue("@id", id);
        cmd.Parameters.AddWithValue("@owner", profileId);
        cmd.Parameters.AddWithValue("@end", expires);
        await cmd.ExecuteNonQueryAsync();
    }

    public async Task<bool> IsActive(string id, int profileId)
    {
        await using var db = new MySqlConnection(connectionString);
        await db.OpenAsync();
        await using var cmd = db.CreateCommand();
        cmd.CommandText = "SELECT 1 FROM jwt_sessions WHERE jti = @id AND profile_id = @owner " +
                          "AND expires_utc > UTC_TIMESTAMP()";
        cmd.Parameters.AddWithValue("@id", id);
        cmd.Parameters.AddWithValue("@owner", profileId);
        return await cmd.ExecuteScalarAsync() != null;
    }

    public async Task Remove(string id)
    {
        await using var db = new MySqlConnection(connectionString);
        await db.OpenAsync();
        await using var cmd = db.CreateCommand();
        cmd.CommandText = "DELETE FROM jwt_sessions WHERE jti = @id";
        cmd.Parameters.AddWithValue("@id", id);
        await cmd.ExecuteNonQueryAsync();
    }
}
