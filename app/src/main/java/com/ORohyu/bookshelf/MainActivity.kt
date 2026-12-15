package com.ORohyu.bookshelf

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ORohyu.bookshelf.ui.screens.BookDetailScreen
import com.ORohyu.bookshelf.ui.screens.BookListScreen
import com.ORohyu.bookshelf.ui.theme.BookShelfTheme
import com.ORohyu.bookshelf.ui.viewmodel.BookViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: BookViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        var keepSplashScreen = true
        splashScreen.setKeepOnScreenCondition { keepSplashScreen }

        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            lifecycleScope.launch {
                delay(1000)
                keepSplashScreen = false
            }
        } else {
            keepSplashScreen = false
        }

        setContent {
            BookShelfTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "list") {
                        composable("list") {
                            BookListScreen(
                                viewModel = viewModel,
                                onBookClick = { book ->
                                    navController.navigate("detail/${book.isbn}")
                                }
                            )
                        }

                        composable("detail/{isbn}") { backStackEntry ->
                            val isbn = backStackEntry.arguments?.getString("isbn") ?: ""
                            val context = LocalContext.current

                            BookDetailScreen(
                                isbn = isbn,
                                viewModel = viewModel,
                                onBackClick = { navController.popBackStack() },

                            )
                        }
                    }
                }
            }
        }
    }
}