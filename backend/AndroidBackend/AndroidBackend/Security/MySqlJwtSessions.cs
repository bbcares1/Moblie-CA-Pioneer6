using MySqlConnector;                                                                                             // Ryan | Parameterised ADO.NET commands for the team's MySQL database.

namespace AndroidBackend.Security;                                                                                // Kept independent of the team's profile and wellness tables.

public class MySqlJwtSessions(string connectionString) : IJwtSessions                                             // Ryan | See database/jwt.sql for the only required table.
{                                                                                                                 // Each request uses a pooled connection.
    public async Task Add(string id, int profileId, DateTime expires)                                             // Register a token after successful login.
    {                                                                                                             // Keep the table small even if a user closes the app without logging out.
        await using var db = new MySqlConnection(connectionString);                                               // Open only for this operation.
        await db.OpenAsync();                                                                                     // Connect to the configured database.
        await using var cleanup = db.CreateCommand();                                                             // Expired IDs can no longer be used.
        cleanup.CommandText = "DELETE FROM jwt_sessions WHERE expires_utc <= UTC_TIMESTAMP() LIMIT 100";          // Bounded cleanup.
        await cleanup.ExecuteNonQueryAsync();                                                                     // No other tables are changed.

        await using var cmd = db.CreateCommand();                                                                 // Store the session ID, never a token or password.
        cmd.CommandText = "INSERT INTO jwt_sessions (jti, profile_id, expires_utc) VALUES (@id, @owner, @end)";   // One row per login.
        cmd.Parameters.AddWithValue("@id", id);                                                                   // Random ID from JwtService.
        cmd.Parameters.AddWithValue("@owner", profileId);                                                         // Authenticated profile.
        cmd.Parameters.AddWithValue("@end", expires);                                                             // UTC expiry from the signed token.
        await cmd.ExecuteNonQueryAsync();                                                                         // Issue the token only after this succeeds.
    }                                                                                                             // End of Add.

    public async Task<bool> IsActive(string id, int profileId)                                                    // Called after signature and expiry checks.
    {                                                                                                             // A missing row means the session is no longer active.
        await using var db = new MySqlConnection(connectionString);                                               // Use the same database as login.
        await db.OpenAsync();                                                                                     // A connection failure cannot grant access.
        await using var cmd = db.CreateCommand();                                                                 // Look up one indexed session.
        cmd.CommandText = "SELECT 1 FROM jwt_sessions WHERE jti = @id AND profile_id = @owner " +                 // Check both identifiers.
                          "AND expires_utc > UTC_TIMESTAMP()";                                                    // Compare timestamps in UTC.
        cmd.Parameters.AddWithValue("@id", id);                                                                   // Validated jti.
        cmd.Parameters.AddWithValue("@owner", profileId);                                                         // Validated profile ID.
        return await cmd.ExecuteScalarAsync() != null;                                                            // True only if the row exists.
    }                                                                                                             // End of IsActive.

    public async Task Remove(string id)                                                                           // Revoke the current token on the server.
    {                                                                                                             // The user's other sessions remain active.
        await using var db = new MySqlConnection(connectionString);                                               // Open a pooled connection.
        await db.OpenAsync();                                                                                     // Connect before executing the delete.
        await using var cmd = db.CreateCommand();                                                                 // Target one session.
        cmd.CommandText = "DELETE FROM jwt_sessions WHERE jti = @id";                                             // Remove that login immediately.
        cmd.Parameters.AddWithValue("@id", id);                                                                   // Use the ID from the validated token.
        await cmd.ExecuteNonQueryAsync();                                                                         // Wait before acknowledging logout.
    }                                                                                                             // End of Remove.
}                                                                                                                 // End of MySqlJwtSessions.
