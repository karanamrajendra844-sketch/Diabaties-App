package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE phoneNumber = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScreeningRecord(record: ScreeningRecordEntity): Long

    @Query("SELECT * FROM screening_records WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeScreeningRecords(userId: Long): Flow<List<ScreeningRecordEntity>>

    @Query("DELETE FROM screening_records WHERE id = :recordId AND userId = :userId")
    suspend fun deleteScreeningRecord(recordId: Long, userId: Long)

    @Query("DELETE FROM screening_records WHERE userId = :userId")
    suspend fun deleteAllScreeningRecordsForUser(userId: Long)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)

    @Transaction
    suspend fun deleteAccountAndAllData(userId: Long) {
        deleteAllScreeningRecordsForUser(userId)
        deleteUserById(userId)
    }
}
