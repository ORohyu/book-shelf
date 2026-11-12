package com.ORohyu.bookshelf.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ORohyu.bookshelf.data.Book
import com.ORohyu.bookshelf.ui.viewmodel.BookViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    isbn: String,
    viewModel: BookViewModel,
    onBackClick: () -> Unit,
    onShareClick: (Book) -> Unit
) {
    val books by viewModel.allBooks.collectAsState(initial = emptyList())
    val book = books.find { it.isbn == isbn }

    if (book == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("找不到这本书")
        }
        return
    }

    var currentPageInput by remember { mutableStateOf(book.currentPage.toString()) }
    var noteInput by remember { mutableStateOf(book.note) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("详情") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { onShareClick(book) }) {
                        Icon(Icons.Default.Share, contentDescription = "分享卡片")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 顶部书籍信息
            Row {
                AsyncImage(
                    model = book.coverUrl,
                    contentDescription = "封面",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(100.dp, 140.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.LightGray)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(text = book.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = book.authors, fontSize = 14.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    // 状态标签
                    AssistChip(
                        onClick = { },
                        label = { Text(book.status) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 阅读进度
            Text("阅读进度", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("总页数：${book.totalPages} 页")
            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = currentPageInput,
                    onValueChange = { currentPageInput = it },
                    label = { Text("当前页码") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Button(onClick = {
                    val newPage = currentPageInput.toIntOrNull() ?: 0
                    viewModel.updateProgress(book, newPage)
                }) {
                    Text("更新")
                }
            }

            // 预估读完时间
            val remainingPages = book.totalPages - book.currentPage
            if (remainingPages > 0 && book.currentPage > 0) {
                val daysRemaining = Math.ceil(remainingPages / 10.0).toInt()
                val finishDate = LocalDate.now().plusDays(daysRemaining.toLong())
                Text(
                    text = "📅 按每天 10 页计算，预计 ${finishDate} 读完",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else if (remainingPages <= 0) {
                Text(
                    text = "🎉 恭喜你，已读完这本书！",
                    color = Color(0xFF4CAF50),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 阅读笔记
            Text("阅读笔记", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("写点什么...") },
                modifier = Modifier.fillMaxWidth().height(120.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    viewModel.updateBookInfo(book, noteInput)
                },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("保存笔记")
            }
        }
    }
}