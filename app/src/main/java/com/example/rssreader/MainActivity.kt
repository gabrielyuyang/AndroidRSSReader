package com.example.rssreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.rssreader.app.navigation.RssReaderNavGraph
import com.example.rssreader.app.ui.theme.RssReaderTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Main activity for the RSS Reader app.
 * 
 * Sets up the Compose UI with navigation and theme.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RssReaderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    RssReaderNavGraph(navController = navController)
                }
            }
        }
    }
}
