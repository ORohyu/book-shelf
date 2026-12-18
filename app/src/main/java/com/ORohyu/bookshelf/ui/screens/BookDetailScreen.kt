package com.ORohyu.bookshelf.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.ORohyu.bookshelf.data.Book
import com.ORohyu.bookshelf.ui.viewmodel.BookViewModel
import com.ORohyu.bookshelf.ui.viewmodel.NoteEntry
import com.ORohyu.bookshelf.ui.viewmodel.parseNoteEntries
import com.ORohyu.bookshelf.utils.ShareUtils
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

private const val FALLBACK_INTRO =
    "这是一本非常精彩的书籍，内容深入浅出，值得反复阅读。书中通过细腻的叙述与扎实的结构，" +
        "把主题层层展开，既有让人会心一笑的细节，也有值得停下来思考的片段，适合在安静的午后慢慢品读。"

private fun formatDate(timestamp: Long): String =
    if (timestamp <= 0L) {
        "未知"
    } else {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(timestamp))
    }

@Composable
private fun monoTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color(0xFF333333),
    unfocusedTextColor = Color(0xFF333333),
    cursorColor = Color.Black,
    focusedBorderColor = Color.Black,
    unfocusedBorderColor = Color(0xFF999999),
    focusedLabelColor = Color.Black,
    unfocusedLabelColor = Color(0xFF777777),
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    isbn: String,
    viewModel: BookViewModel,
    onBackClick: () -> Unit
) {
    val books by viewModel.allBooks.collectAsState(initial = emptyList())
    val book = books.find { it.isbn == isbn }
    val context = LocalContext.current

    if (book == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("找不到这本书")
        }
        return
    }

    var currentPageInput by remember { mutableStateOf(book.currentPage.toString()) }
    var noteInput by remember { mutableStateOf("") }

    var sortAscending by remember { mutableStateOf(false) }
    val noteHistory = remember(book.note) { parseNoteEntries(book.note) }
    val sortedNotes = remember(noteHistory, sortAscending) {
        if (sortAscending) {
            noteHistory.sortedBy { it.timestamp ?: "" }
        } else {
            noteHistory.sortedByDescending { it.timestamp ?: "" }
        }
    }
    var noteToDelete by remember { mutableStateOf<NoteEntry?>(null) }

    var showShareDialog by remember { mutableStateOf(false) }
    var shareBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var themeType by remember { mutableStateOf(0) }
    var shareCoverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedShareEntry by remember { mutableStateOf<NoteEntry?>(null) }
    var noteMenuExpanded by remember { mutableStateOf(false) }

    // Keep the selected note valid if the underlying history changes
    LaunchedEffect(noteHistory) {
        val current = selectedShareEntry
        if (current != null && noteHistory.none { it.raw == current.raw }) {
            selectedShareEntry = noteHistory.firstOrNull()
        }
    }

    LaunchedEffect(showShareDialog, themeType, selectedShareEntry) {
        if (!showShareDialog) return@LaunchedEffect
        if (shareCoverBitmap == null && !book.coverUrl.isNullOrBlank()) {
            shareCoverBitmap = ShareUtils.loadCoverBitmap(context, book.coverUrl)
        }
        shareBitmap = ShareUtils.generateShareCard(
            context = context,
            title = book.title,
            author = book.authors,
            note = selectedShareEntry?.content ?: "",
            status = book.status,
            currentPage = book.currentPage,
            totalPages = book.totalPages,
            coverBitmap = shareCoverBitmap,
            themeType = themeType
        )
    }

    val progress = if (book.totalPages > 0) {
        (book.currentPage.toFloat() / book.totalPages).coerceIn(0f, 1f)
    } else {
        0f
    }

    Scaffold(
        containerColor = Color(0xFFF7F8FA),
        topBar = {
            TopAppBar(
                title = { Text("详情") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF7F8FA)
                ),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        selectedShareEntry = noteHistory.firstOrNull()
                        showShareDialog = true
                    }) {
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
            Row {
                AsyncImage(
                    model = book.coverUrl,
                    contentDescription = "封面",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(100.dp, 140.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF5F5F5))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = book.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = book.authors, fontSize = 14.sp, color = Color(0xFF666666))
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFF0F0F0))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(book.status, fontSize = 12.sp, color = Color(0xFF666666))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("书籍信息", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333))
            Spacer(modifier = Modifier.height(8.dp))
            Text("ISBN：${book.isbn}", fontSize = 14.sp, color = Color(0xFF555555))
            Spacer(modifier = Modifier.height(4.dp))
            Text("入库时间：${formatDate(book.lastReadAt)}", fontSize = 14.sp, color = Color(0xFF555555))

            Spacer(modifier = Modifier.height(24.dp))

            Text("阅读进度", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333))
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color.Black,
                trackColor = Color(0xFFEEEEEE),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${(progress * 100).toInt()}% · ${book.currentPage} / ${book.totalPages} 页",
                fontSize = 13.sp,
                color = Color(0xFF666666)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = currentPageInput,
                    onValueChange = { currentPageInput = it },
                    label = { Text("当前页码") },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Button(
                    onClick = {
                        val newPage = currentPageInput.toIntOrNull() ?: 0
                        viewModel.updateProgress(book, newPage)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Black,
                        contentColor = Color.White
                    )
                ) {
                    Text("更新")
                }
            }

            val remainingPages = book.totalPages - book.currentPage
            if (remainingPages > 0 && book.currentPage > 0) {
                val daysRemaining = Math.ceil(remainingPages / 10.0).toInt()
                val finishDate = LocalDate.now().plusDays(daysRemaining.toLong())
                Text(
                    text = "按每天 10 页计算，预计 ${finishDate} 读完",
                    color = Color(0xFF333333),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else if (remainingPages <= 0) {
                Text(
                    text = "✓ 恭喜你，已读完这本书",
                    color = Color.Black,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("书籍简介", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = book.description.ifBlank { FALLBACK_INTRO },
                fontSize = 14.sp,
                color = Color(0xFF666666),
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("新增笔记", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("写点什么...") },
                colors = monoTextFieldColors(),
                modifier = Modifier.fillMaxWidth().height(120.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (noteInput.isBlank()) {
                        Toast.makeText(context, "笔记内容不能为空", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.appendNote(book, noteInput)
                        noteInput = ""
                        Toast.makeText(context, "笔记已保存", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.align(Alignment.End),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black,
                    contentColor = Color.White
                )
            ) {
                Text("保存笔记")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("历史记录", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333))
                TextButton(
                    onClick = { sortAscending = !sortAscending },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF333333))
                ) {
                    Text(
                        text = if (sortAscending) "时间正序 ↑" else "时间倒序 ↓",
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (sortedNotes.isEmpty()) {
                Text("暂无历史记录，写下第一条笔记吧", fontSize = 14.sp, color = Color(0xFF999999))
            } else {
                sortedNotes.forEach { entry ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFEEEEEE))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.timestamp?.let { "【$it】" } ?: "未标记时间",
                                    fontSize = 11.sp,
                                    color = Color(0xFF999999)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.content,
                                    fontSize = 13.sp,
                                    color = Color(0xFF555555),
                                    lineHeight = 20.sp
                                )
                            }
                            IconButton(onClick = { noteToDelete = entry }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "删除笔记",
                                    tint = Color(0xFF999999),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareDialog && shareBitmap != null) {
        Dialog(onDismissRequest = {
            noteMenuExpanded = false
            showShareDialog = false
        }) {
            Card(
                modifier = Modifier.padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("分享预览", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333))
                    Spacer(modifier = Modifier.height(16.dp))

                    Image(
                        bitmap = shareBitmap!!.asImageBitmap(),
                        contentDescription = "卡片预览",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("选择要分享的笔记", fontSize = 12.sp, color = Color(0xFF999999))
                    Spacer(modifier = Modifier.height(6.dp))
                    val selectedNoteLabel = selectedShareEntry?.let { entry ->
                        val prefix = entry.timestamp?.let { "【$it】" } ?: ""
                        "$prefix ${entry.content.replace('\n', ' ')}".trim()
                    } ?: "暂无笔记，使用默认文案"
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { if (noteHistory.isNotEmpty()) noteMenuExpanded = true },
                            enabled = noteHistory.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFDDDDDD)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF333333),
                                disabledContentColor = Color(0xFF999999)
                            )
                        ) {
                            Text(
                                text = selectedNoteLabel,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = noteMenuExpanded,
                            onDismissRequest = { noteMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 240.dp)
                        ) {
                            noteHistory.forEach { entry ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = entry.timestamp?.let { "【$it】" } ?: "未标记时间",
                                                fontSize = 11.sp,
                                                color = Color(0xFF999999)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = entry.content,
                                                fontSize = 13.sp,
                                                color = Color(0xFF333333),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedShareEntry = entry
                                        noteMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("选择模板", fontSize = 12.sp, color = Color(0xFF999999))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        ShareThemeSwatch(
                            label = "极简白",
                            color = Color.White,
                            selected = themeType == 0,
                            onClick = { themeType = 0 }
                        )
                        ShareThemeSwatch(
                            label = "暗夜黑",
                            color = Color(0xFF1C1C1E),
                            selected = themeType == 1,
                            onClick = { themeType = 1 }
                        )
                        ShareThemeSwatch(
                            label = "莫兰迪灰",
                            color = Color(0xFFE6E4E0),
                            selected = themeType == 2,
                            onClick = { themeType = 2 }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                noteMenuExpanded = false
                                showShareDialog = false
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF333333))
                        ) {
                            Text("取消")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                ShareUtils.shareBitmap(context, shareBitmap!!)
                                noteMenuExpanded = false
                                showShareDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Black,
                                contentColor = Color.White
                            )
                        ) {
                            Text("分享")
                        }
                    }
                }
            }
        }
    }

    noteToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 0.dp,
            title = {
                Text("删除笔记", color = Color(0xFF333333), fontWeight = FontWeight.Bold)
            },
            text = {
                Text("确定要删除这条笔记吗？删除后无法恢复。", color = Color(0xFF333333))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteNote(book, target)
                        noteToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black)
                ) {
                    Text("删除", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { noteToDelete = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF999999))
                ) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun ShareThemeSwatch(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) Color.Black else Color(0xFFDDDDDD),
                    shape = CircleShape
                )
                .clickable(onClick = onClick)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (selected) Color(0xFF333333) else Color(0xFF999999)
        )
    }
}
