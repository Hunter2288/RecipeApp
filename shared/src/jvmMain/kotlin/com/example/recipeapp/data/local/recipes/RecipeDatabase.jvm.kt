package com.example.recipeapp.data.local.recipes

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File

actual fun getDatabaseBuilder(): RoomDatabase.Builder<RecipeDatabase> {
    val databaseFile = File(System.getProperty("user.home"), ".recipeapp/recipes.db")
    databaseFile.parentFile?.mkdirs()
    return Room.databaseBuilder<RecipeDatabase>(databaseFile.absolutePath)
        .setDriver(BundledSQLiteDriver())
}
