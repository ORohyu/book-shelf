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
                            // 在 Composable 内部获取 context 是最安全的
                            val context = LocalContext.current

                            BookListScreen(
                                viewModel = viewModel,
                                onAddClick = {
                                    Toast.makeText(context, "正在获取图书信息...", Toast.LENGTH_SHORT).show()
                                    viewModel.addBookByIsbn("9787115428028")
                                },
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
                                onShareClick = { book ->
                                    Toast.makeText(context, "准备分享: ${book.title}", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}