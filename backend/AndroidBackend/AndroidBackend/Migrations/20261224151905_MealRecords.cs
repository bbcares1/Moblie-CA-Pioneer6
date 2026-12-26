using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace AndroidBackend.Migrations
{
    /// <inheritdoc />
    public partial class MealRecords : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Meals_users_ProfileId",
                table: "Meals");

            migrationBuilder.RenameTable(
                name: "Meals",
                newName: "meal_records");

            migrationBuilder.RenameIndex(
                name: "IX_Meals_ProfileId",
                table: "meal_records",
                newName: "IX_meal_records_ProfileId");

            migrationBuilder.AddColumn<string>(
                name: "MealType",
                table: "meal_records",
                type: "varchar(20)",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "Notes",
                table: "meal_records",
                type: "longtext",
                nullable: true);

            migrationBuilder.AddColumn<byte[]>(
                name: "Photo",
                table: "meal_records",
                type: "mediumblob",
                nullable: true);

            migrationBuilder.AddForeignKey(
                name: "FK_meal_records_users_ProfileId",
                table: "meal_records",
                column: "ProfileId",
                principalTable: "users",
                principalColumn: "UserId",
                onDelete: ReferentialAction.Restrict);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_meal_records_users_ProfileId",
                table: "meal_records");

            migrationBuilder.DropColumn(
                name: "MealType",
                table: "meal_records");

            migrationBuilder.DropColumn(
                name: "Notes",
                table: "meal_records");

            migrationBuilder.DropColumn(
                name: "Photo",
                table: "meal_records");

            migrationBuilder.RenameTable(
                name: "meal_records",
                newName: "Meals");

            migrationBuilder.RenameIndex(
                name: "IX_meal_records_ProfileId",
                table: "Meals",
                newName: "IX_Meals_ProfileId");

            migrationBuilder.AddForeignKey(
                name: "FK_Meals_users_ProfileId",
                table: "Meals",
                column: "ProfileId",
                principalTable: "users",
                principalColumn: "UserId",
                onDelete: ReferentialAction.Restrict);
        }
    }
}
