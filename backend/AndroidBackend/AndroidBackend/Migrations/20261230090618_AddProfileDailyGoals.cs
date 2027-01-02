using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace AndroidBackend.Migrations
{
    /// <inheritdoc />
    public partial class AddProfileDailyGoals : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<int>(
                name: "ExerciseGoalMinutes",
                table: "user_profiles",
                type: "int",
                nullable: false,
                defaultValue: 30);

            migrationBuilder.AddColumn<int>(
                name: "NutritionGoalCalories",
                table: "user_profiles",
                type: "int",
                nullable: false,
                defaultValue: 2000);

            migrationBuilder.AddColumn<decimal>(
                name: "SleepGoalHours",
                table: "user_profiles",
                type: "decimal(4,1)",
                precision: 4,
                scale: 1,
                nullable: false,
                defaultValue: 8.0m);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "ExerciseGoalMinutes",
                table: "user_profiles");

            migrationBuilder.DropColumn(
                name: "NutritionGoalCalories",
                table: "user_profiles");

            migrationBuilder.DropColumn(
                name: "SleepGoalHours",
                table: "user_profiles");
        }
    }
}
