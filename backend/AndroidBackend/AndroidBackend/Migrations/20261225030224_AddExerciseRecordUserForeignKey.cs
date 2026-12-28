using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace AndroidBackend.Migrations
{
    /// <inheritdoc />
    public partial class AddExerciseRecordUserForeignKey : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.CreateIndex(
                name: "IX_exercise_records_ProfileId",
                table: "exercise_records",
                column: "ProfileId");

            migrationBuilder.AddForeignKey(
                name: "FK_exercise_records_users_ProfileId",
                table: "exercise_records",
                column: "ProfileId",
                principalTable: "users",
                principalColumn: "UserId",
                onDelete: ReferentialAction.Restrict);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_exercise_records_users_ProfileId",
                table: "exercise_records");

            migrationBuilder.DropIndex(
                name: "IX_exercise_records_ProfileId",
                table: "exercise_records");
        }
    }
}
