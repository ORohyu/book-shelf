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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ORohyu.bookshelf.ui.screens.BookDetailScreen
import com.ORohyu.bookshelf.ui.screens.BookListScreen
import com.ORohyu.bookshelf.ui.theme.BookShelfTheme
import com.ORohyu.bookshelf.ui.viewmodel.BookViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: BookViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BookShelfTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "list") {
                        // 1. 书架列表页
                        composable("list") {
                            BookListScreen(
                                viewModel = viewModel,
                                // onAddClick 已经被删除了，扫码逻辑移到了 BookListScreen 内部
                                onBookClick = { book ->
                                    navController.navigate("detail/${book.isbn}")
                                }
                            )
                        }

                        // 2. 详情页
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