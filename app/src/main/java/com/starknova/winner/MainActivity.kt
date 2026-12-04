package com.starknova.winner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.starknova.winner.data.WinnerDatabase
import com.starknova.winner.ui.FootballManagement
import com.starknova.winner.ui.theme.WinnerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = WinnerDatabase.getInstance(applicationContext)
        setContent {
            WinnerTheme {
                FootballManagement(database = database)
            }
        }
    }
}
