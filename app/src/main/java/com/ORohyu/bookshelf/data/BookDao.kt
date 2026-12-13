package com.ORohyu.bookshelf.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    // 获取所有书籍，按最后阅读时间排序，返回 Flow 方便 UI 自动更新
    @Query("SELECT * FROM books ORDER BY lastReadAt DESC")
    fun getAllBooks(): Flow<List<Book>>

    // 按状态筛选（想读 / 在读 / 已读完）
    @Query("SELECT * FROM books WHERE status = :status ORDER BY lastReadAt DESC")
    fun getBooksByStatus(status: String): Flow<List<Book>>

    // 插入或更新一本书
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(book: Book)

    // 仅用于补齐缺失封面（一次性查询，不改表结构）
    @Query("SELECT * FROM books WHERE coverUrl IS NULL")
    suspend fun getBooksWithoutCover(): List<Book>

    // 删除一本书
    @Delete
    suspend fun delete(book: Book)
}