package com.example.recipeapp.data.local.recipes

import androidx.room3.Room
import androidx.room3.RoomDatabase
import platform.Foundation.NSHomeDirectory

actual fun getDatabaseBuilder(): RoomDatabase.Builder<RecipeDatabase> =
    Room.databaseBuilder<RecipeDatabase>(NSHomeDirectory() + "/recipes.db")
