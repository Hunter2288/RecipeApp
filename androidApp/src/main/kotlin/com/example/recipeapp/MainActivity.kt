package com.example.recipeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import eu.anifantakis.lib.ksafe.KSafe
import com.example.recipeapp.data.local.recipes.initializeRecipeDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        initializeRecipeDatabase(applicationContext)

        setContent {
            App(KSafe(applicationContext))
        }
    }
}

