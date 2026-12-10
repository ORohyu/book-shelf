package com.ORohyu.bookshelf.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ORohyu.bookshelf.data.AppDatabase
import com.ORohyu.bookshelf.data.Book
import com.ORohyu.bookshelf.data.BookRepository
import com.ORohyu.bookshelf.data.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class BookViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).bookDao()
    private val repository = BookRepository(RetrofitClient.api, dao)

    // 所有书籍列表的 Flow
    val allBooks = repository.getAllBooks()

    // 控制加载状态：null 表示空闲，true 表示正在搜索，false 表示搜索结束
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // 错误提示信息
    private val _errorMsg = MutableStateFlow<String?>(null)
    val errorMsg: StateFlow<String?> = _errorMsg

    // 扫描或输入 ISBN 后调用的方法
    fun addBookByIsbn(isbn: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMsg.value = null

            val result = repository.fetchAndSaveByIsbn(isbn)

            if (result == null) {
                _errorMsg.value = "未找到该图书或网络异常，请重试"
            }

            _isLoading.value = false
        }
    }

    // 更新阅读进度
    fun updateProgress(book: Book, newPage: Int) {
        viewModelScope.launch {
            // 这里就是我们之前说的：状态自动流转
            val newStatus = when {
                newPage >= book.totalPages && book.totalPages > 0 -> "已读完"
                newPage > 0 -> "在读"
                else -> book.status
            }
            // 拷贝一个新对象修改数据，然后保存
            val updatedBook = book.copy(
                currentPage = newPage,
                status = newStatus,
                lastReadAt = System.currentTimeMillis()
            )
            repository.updateBook(updatedBook)
        }
    }

    // 保存笔记（不改动阅读进度，只更新笔记）
    fun updateBookInfo(book: Book, newNote: String) {
        viewModelScope.launch {
            val updatedBook = book.copy(note = newNote)
            repository.updateBook(updatedBook)
        }
    }

    // 删除一本书
    fun deleteBook(book: Book) {
        viewModelScope.launch {
            repository.deleteBook(book)
        }
    }

    // 清除错误信息
    fun clearError() {
        _errorMsg.value = null
    }
}