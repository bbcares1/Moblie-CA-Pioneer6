using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace AndroidBackend.Migrations
{
    /// <inheritdoc />
    public partial class AddSleepNotes : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<string>(
                name: "Notes",
                table: "sleep_records",
                type: "varchar(500)",
                maxLength: 500,
                nullable: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "Notes",
                table: "sleep_records");
        }
    }
}
