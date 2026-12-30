using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace AndroidBackend.Migrations
{
    /// <inheritdoc />
    public partial class AddProfileGoals : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<int>(
                name: "CalorieGoalKcal",
                table: "user_profiles",
                type: "int",
                nullable: true);

            migrationBuilder.AddColumn<int>(
                name: "ExerciseGoalMinutes",
                table: "user_profiles",
                type: "int",
                nullable: true);

            migrationBuilder.AddColumn<decimal>(
                name: "SleepGoalHours",
                table: "user_profiles",
                type: "decimal(4,2)",
                precision: 4,
                scale: 2,
                nullable: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "CalorieGoalKcal",
                table: "user_profiles");

            migrationBuilder.DropColumn(
                name: "ExerciseGoalMinutes",
                table: "user_profiles");

            migrationBuilder.DropColumn(
                name: "SleepGoalHours",
                table: "user_profiles");
        }
    }
}
