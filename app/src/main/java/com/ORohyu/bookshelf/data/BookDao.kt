package com.ORohyu.bookshelf.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY lastReadAt DESC")
    fun getAllBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE status = :status ORDER BY lastReadAt DESC")
    fun getBooksByStatus(status: String): Flow<List<Book>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(book: Book)

    @Query("SELECT * FROM books WHERE coverUrl IS NULL")
    suspend fun getBooksWithoutCover(): List<Book>

    @Delete
    suspend fun delete(book: Book)
}