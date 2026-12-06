package com.example.recipeapp.data.local.recipes

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** Copies each ingredient row while deriving a normalized search key. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `recipe_ingredients_new` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`recipeId` INTEGER NOT NULL, " +
                "`ingredientText` TEXT NOT NULL, " +
                "`ingredientSearchKey` TEXT NOT NULL, " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        connection.execSQL(
            "INSERT INTO `recipe_ingredients_new` (`id`, `recipeId`, `ingredientText`, `ingredientSearchKey`) " +
                "SELECT `id`, `recipeId`, `ingredient`, lower(trim(`ingredient`)) FROM `recipe_ingredients`"
        )
        connection.execSQL("DROP TABLE `recipe_ingredients`")
        connection.execSQL("ALTER TABLE `recipe_ingredients_new` RENAME TO `recipe_ingredients`")
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_recipeId` " +
                "ON `recipe_ingredients` (`recipeId`)"
        )
    }
}
