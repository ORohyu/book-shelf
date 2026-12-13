package com.ORohyu.bookshelf.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.SubcomposeAsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.ORohyu.bookshelf.data.Book
import com.ORohyu.bookshelf.ui.scan.PortraitCaptureActivity
import com.ORohyu.bookshelf.ui.viewmodel.BookViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// 分类筛选：全部 + 三种阅读状态（与 Book.status 的中文字符串保持一致）
private const val STATUS_ALL = "全部"
private val STATUS_FILTERS = listOf(STATUS_ALL, "想读", "在读", "已读完")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BookListScreen(
    viewModel: BookViewModel,
    onBookClick: (Book) -> Unit
) {
    val books by viewModel.allBooks.collectAsState(initial = emptyList())
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMsg by viewModel.errorMsg.collectAsState()
    val context = LocalContext.current

    // 添加失败（或网络异常）时用 Toast 提示，提示后清空状态
    LaunchedEffect(errorMsg) {
        errorMsg?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var showInputDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var bookToDelete by remember { mutableStateOf<Book?>(null) }
    var manualIsbn by remember { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf(STATUS_ALL) }

    // 按所选分类过滤，列表数据本身仍由 Room 的 Flow 驱动
    val filteredBooks = if (selectedStatus == STATUS_ALL) {
        books
    } else {
        books.filter { it.status == selectedStatus }
    }

    // 筛选芯片：选中为黑色胶囊，未选中为白底 + 极小阴影
    val filterChipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color.White,
        labelColor = Color(0xFF555555),
        selectedContainerColor = Color(0xFF222222),
        selectedLabelColor = Color.White
    )
    val scope = rememberCoroutineScope()

    // 1. 注册 ZXing 扫码回调
    val barcodeLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            val isbn = result.contents
            Toast.makeText(context, "扫码成功: $isbn", Toast.LENGTH_SHORT).show()
            viewModel.addBookByIsbn(isbn)
        } else {
            Toast.makeText(context, "扫码取消或失败", Toast.LENGTH_SHORT).show()
        }
    }

    // 2. 启动 ZXing 扫码
    val startScan: () -> Unit = {
        val options = ScanOptions()
        // 只识别一维条形码（EAN/UPC/Code128 等），去掉二维码干扰，提升解析速度
        options.setDesiredBarcodeFormats(ScanOptions.ONE_D_CODE_TYPES)
        // 竖屏扫码，提示文字更贴合书籍条形码场景
        options.setOrientationLocked(true)
        options.setPrompt("请将图书条形码放入框内")
        options.setCameraId(0) // 后置摄像头
        options.setBeepEnabled(true)
        options.setBarcodeImageEnabled(true)
        // 竖屏下让扫描框呈较宽的矩形，方便扫横向条形码
        // ZXing 4.3.0 的 ScanOptions 没有 setAspectRatio，改在自定义 CaptureActivity 里设置取景框尺寸
        options.setCaptureActivity(PortraitCaptureActivity::class.java)
        barcodeLauncher.launch(options)
    }

    // 3. 相机权限申请：有权限直接扫码，被拒绝则弹窗引导
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startScan()
        } else {
            showPermissionDialog = true
        }
    }

    // 4. 从相册选择图片并解码条形码
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val isbn = decodeBarcodeFromUri(context, uri)
                if (isbn != null) {
                    Toast.makeText(context, "扫码成功: $isbn", Toast.LENGTH_SHORT).show()
                    viewModel.addBookByIsbn(isbn)
                } else {
                    Toast.makeText(context, "未识别到条形码", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text("添加图书", color = Color(0xFF333333), fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Button(
                        onClick = {
                            showAddDialog = false
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startScan()
                            } else {
                                // 没权限时先申请，回调里再决定扫码还是弹窗提示
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black,
                            contentColor = Color.White
                        )
                    ) {
                        Text("相机扫码")
                    }
                    Button(
                        onClick = {
                            showAddDialog = false
                            galleryLauncher.launch("image/*")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black,
                            contentColor = Color.White
                        )
                    ) {
                        Text("从相册选图")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAddDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF333333))
                ) {
                    Text("取消")
                }
            }
        )
    }

    if (showInputDialog) {
        AlertDialog(
            onDismissRequest = { showInputDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text("手动添加图书", color = Color(0xFF333333), fontWeight = FontWeight.Bold)
            },
            text = {
                OutlinedTextField(
                    value = manualIsbn,
                    onValueChange = { manualIsbn = it },
                    label = { Text("请输入 ISBN (纯数字)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Black,
                        unfocusedBorderColor = Color(0xFF999999),
                        cursorColor = Color.Black,
                        focusedLabelColor = Color.Black,
                        unfocusedLabelColor = Color(0xFF777777)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (manualIsbn.isNotBlank()) {
                            viewModel.addBookByIsbn(manualIsbn)
                            manualIsbn = ""
                            showInputDialog = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Black,
                        contentColor = Color.White
                    )
                ) {
                    Text("添加")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showInputDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF999999))
                ) {
                    Text("取消")
                }
            }
        )
    }

    // 相机权限被拒绝时的引导弹窗
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text("需要相机权限", color = Color(0xFF333333), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "需要相机权限才能扫码，您可以选择前往设置开启，或者长按加号手动输入 ISBN。",
                    color = Color(0xFF333333)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black)
                ) {
                    Text("去设置", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPermissionDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF999999))
                ) {
                    Text("取消")
                }
            }
        )
    }

    // 长按书籍弹出的删除确认框
    val targetBook = bookToDelete
    if (showDeleteDialog && targetBook != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                bookToDelete = null
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text("删除书籍", color = Color(0xFF333333), fontWeight = FontWeight.Bold)
            },
            text = {
                Text("确定要删除《${targetBook.title}》吗？", color = Color(0xFF333333))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        targetBook?.let { viewModel.deleteBook(it) }
                        showDeleteDialog = false
                        bookToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black)
                ) {
                    Text("删除", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        bookToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF999999))
                ) {
                    Text("取消")
                }
            }
        )
    }

    // 添加图书期间的全局 Loading 弹窗，请求结束后自动关闭
    if (isLoading) {
        Dialog(onDismissRequest = { /* 请求进行中，不允许手动关闭 */ }) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("正在添加，请稍候...")
                }
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF7F8FA),
        topBar = {
            TopAppBar(
                title = { Text("我的书架", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF7F8FA)
                ),
                actions = {
                    // 点击扫码，长按手动输入
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .combinedClickable(
                                onClick = { showAddDialog = true },
                                onLongClick = { showInputDialog = true }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "添加", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 分类筛选：全部 / 想读 / 在读 / 已读完
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(STATUS_FILTERS) { status ->
                    val isSelected = selectedStatus == status
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedStatus = status },
                        label = { Text(status) },
                        shape = RoundedCornerShape(50),
                        border = null,
                        colors = filterChipColors,
                        modifier = Modifier.shadow(
                            elevation = if (isSelected) 0.dp else 1.dp,
                            shape = RoundedCornerShape(50)
                        )
                    )
                }
            }

            if (filteredBooks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFFB0B0B0),
                            modifier = Modifier.size(96.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (selectedStatus == STATUS_ALL) {
                                "书架空空如也，点击右上角扫码，长按手动输入~"
                            } else {
                                "「$selectedStatus」分类下还没有书籍"
                            },
                            color = Color(0xFFB0B0B0),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                    items(filteredBooks, key = { it.isbn }) { book ->
                        BookItemCard(
                            book = book,
                            onClick = { onBookClick(book) },
                            onLongClick = {
                                bookToDelete = book
                                showDeleteDialog = true
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookItemCard(book: Book, onClick: () -> Unit, onLongClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp, 80.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF5F5F5)),
                contentAlignment = Alignment.Center
            ) {
                if (book.coverUrl == null) {
                    Text("无封面", fontSize = 10.sp, color = Color(0xFF999999))
                } else {
                    SubcomposeAsyncImage(
                        model = book.coverUrl?.trim(),
                        contentDescription = "封面",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFFB0B0B0)
                                )
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("无封面", fontSize = 10.sp, color = Color(0xFF999999))
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // 书名与作者之间留出更明显的呼吸感
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = book.authors,
                    fontSize = 14.sp,
                    color = Color(0xFF666666),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                // 极简中性标签：浅灰底 + 深灰字
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF0F0F0))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = book.status,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF666666)
                    )
                }
            }
        }
    }
}

private suspend fun decodeBarcodeFromUri(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val maxSide = 1600
            val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height))
            val working = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt(),
                    (bitmap.height * scale).toInt(),
                    true
                )
            } else {
                bitmap
            }

            val pixels = IntArray(working.width * working.height)
            working.getPixels(pixels, 0, working.width, 0, 0, working.width, working.height)

            val source = RGBLuminanceSource(working.width, working.height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf<DecodeHintType, Any>(
                DecodeHintType.POSSIBLE_FORMATS to listOf(
                    BarcodeFormat.EAN_13,
                    BarcodeFormat.EAN_8,
                    BarcodeFormat.UPC_A,
                    BarcodeFormat.UPC_E,
                    BarcodeFormat.CODE_128
                )
            )

            MultiFormatReader().decode(binaryBitmap, hints).text
        } catch (e: Exception) {
            null
        }
    }