package com.example.recipeapp.data.remote.recipes

import com.example.recipeapp.domain.recipes.Recipe
import kotlin.test.Test
import kotlin.test.assertEquals

class RecipeDtoMapperTest {
    @Test
    fun mapsAllRecipeFieldsToDomain() {
        val dto = RecipeDto(
            id = 9,
            name = " Borshch ",
            cuisine = "Ukrainian",
            difficulty = "Medium",
            prepTimeMinutes = 20,
            cookTimeMinutes = 45,
            servings = 6,
            rating = 4.8,
            ingredients = listOf("beet", "potato"),
            instructions = listOf("Chop", "Cook"),
            image = "borshch.jpg",
            caloriesPerServing = 250.0,
            tags = listOf("soup"),
            mealType = listOf("dinner"),
            userId = 31,
            reviewCount = 12,
        )

        assertEquals(
            Recipe(
                id = 9,
                name = " Borshch ",
                cuisine = "Ukrainian",
                difficulty = "Medium",
                prepTimeMinutes = 20,
                cookTimeMinutes = 45,
                servings = 6,
                rating = 4.8,
                ingredients = listOf("beet", "potato"),
                instructions = listOf("Chop", "Cook"),
                image = "borshch.jpg",
                caloriesPerServing = 250.0,
                tags = listOf("soup"),
                mealTypes = listOf("dinner"),
                userId = 31,
                reviewCount = 12,
            ),
            dto.toDomain(),
        )
    }

    @Test
    fun missingOptionalDtoValuesUseDefaults() {
        val dto = RecipeDto(id = 1, name = "Simple")

        assertEquals(Recipe(1, "Simple", "", "", 0, 0, 0, 0.0, emptyList(), emptyList()), dto.toDomain())
    }
}
