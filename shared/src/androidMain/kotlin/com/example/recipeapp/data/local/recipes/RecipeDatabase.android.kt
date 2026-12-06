package com.example.recipeapp.data.local.recipes

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

private lateinit var databaseContext: Context

fun initializeRecipeDatabase(context: Context) {
    databaseContext = context.applicationContext
}

actual fun getDatabaseBuilder(): RoomDatabase.Builder<RecipeDatabase> =
    Room.databaseBuilder<RecipeDatabase>(databaseContext, "recipes.db")
