package com.example.rssreader.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.rssreader.app.ui.ArticleDetailScreen
import com.example.rssreader.app.ui.ArticleListScreen
import com.example.rssreader.app.ui.FeedListScreen

/**
 * Navigation graph for the RSS Reader app.
 * 
 * Defines all navigation routes and screen transitions.
 * 
 * Requirements: 4.1
 */
@Composable
fun RssReaderNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.FeedList.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Feed list screen
        composable(route = Screen.FeedList.route) {
            FeedListScreen(
                onFeedClick = { feedId ->
                    navController.navigate(Screen.ArticleList.createRoute(feedId))
                },
                onAddFeedClick = {
                    // Dialog is handled within FeedListScreen
                }
            )
        }
        
        // Article list screen (all articles or filtered by feed)
        composable(
            route = Screen.ArticleList.route,
            arguments = listOf(
                navArgument("feedId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val feedId = backStackEntry.arguments?.getString("feedId")
            ArticleListScreen(
                feedId = feedId,
                onArticleClick = { articleId ->
                    navController.navigate(Screen.ArticleDetail.createRoute(articleId))
                }
            )
        }
        
        // Article detail screen
        composable(
            route = Screen.ArticleDetail.route,
            arguments = listOf(
                navArgument("articleId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val articleId = backStackEntry.arguments?.getString("articleId")
                ?: throw IllegalArgumentException("articleId is required")
            
            ArticleDetailScreen(
                articleId = articleId,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

/**
 * Sealed class representing all navigation destinations in the app.
 */
sealed class Screen(val route: String) {
    /**
     * Feed list screen - displays all RSS feed subscriptions
     */
    data object FeedList : Screen("feed_list")
    
    /**
     * Article list screen - displays articles (all or filtered by feed)
     * 
     * Route: "article_list?feedId={feedId}"
     */
    data object ArticleList : Screen("article_list?feedId={feedId}") {
        fun createRoute(feedId: String? = null): String {
            return if (feedId != null) {
                "article_list?feedId=$feedId"
            } else {
                "article_list"
            }
        }
    }
    
    /**
     * Article detail screen - displays full article content
     * 
     * Route: "article_detail/{articleId}"
     */
    data object ArticleDetail : Screen("article_detail/{articleId}") {
        fun createRoute(articleId: String): String {
            return "article_detail/$articleId"
        }
    }
}
