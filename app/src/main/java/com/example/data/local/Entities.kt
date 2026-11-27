package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["phoneNumber"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneNumber: String,
    val passwordHash: String,
    val passwordSalt: String,
    val authModeLabel: String = "Local Secure Device Account",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "screening_records",
    indices = [Index(value = ["userId"])]
)
data class ScreeningRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val ageYears: Int,
    val glucoseMgDl: Double,
    val bmi: Double,
    val bloodPressureMmHg: Double,
    val modelTypeName: String,
    val riskCategoryName: String,
    val calibratedProbability: Double,
    val topFactor: String,
    val createdAt: Long = System.currentTimeMillis()
)
