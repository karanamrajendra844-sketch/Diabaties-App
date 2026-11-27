package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.SecurityHasher
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val appDao: AppDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    val activeUserId: Flow<Long?> = preferencesRepository.activeUserId

    fun observeUser(userId: Long): Flow<UserEntity?> = appDao.observeUserById(userId)

    fun normalizePhoneNumber(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        val hasPlus = trimmed.startsWith("+")
        val digitsOnly = trimmed.filter { it.isDigit() }
        return if (hasPlus) "+$digitsOnly" else digitsOnly
    }

    fun validatePhoneNumber(rawPhone: String): String? {
        val normalized = normalizePhoneNumber(rawPhone)
        val digitsCount = normalized.count { it.isDigit() }
        return when {
            digitsCount == 0 -> "Please enter your phone number."
            digitsCount < 10 -> "Phone number must include at least 10 digits."
            digitsCount > 15 -> "Phone number cannot exceed 15 digits."
            else -> null
        }
    }

    suspend fun register(
        fullName: String,
        rawPhone: String,
        passcode: String
    ): Result<UserEntity> {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your full name (at least 2 characters)."))
        }
        val phoneError = validatePhoneNumber(rawPhone)
        if (phoneError != null) {
            return Result.failure(IllegalArgumentException(phoneError))
        }
        if (passcode.length < 6) {
            return Result.failure(IllegalArgumentException("Passcode must be at least 6 characters for account protection."))
        }

        val normalizedPhone = normalizePhoneNumber(rawPhone)
        val existing = appDao.getUserByPhone(normalizedPhone)
        if (existing != null) {
            return Result.failure(IllegalStateException("An account with this phone number already exists. Please sign in."))
        }

        val salt = SecurityHasher.generateSaltBase64()
        val hash = SecurityHasher.hashPasscode(passcode, salt)
        val newUser = UserEntity(
            fullName = cleanName,
            phoneNumber = normalizedPhone,
            passwordHash = hash,
            passwordSalt = salt
        )
        val id = appDao.insertUser(newUser)
        val savedUser = newUser.copy(id = id)
        preferencesRepository.setActiveUserId(id)
        return Result.success(savedUser)
    }

    suspend fun login(
        rawPhone: String,
        passcode: String
    ): Result<UserEntity> {
        val phoneError = validatePhoneNumber(rawPhone)
        if (phoneError != null) {
            return Result.failure(IllegalArgumentException(phoneError))
        }
        if (passcode.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your passcode."))
        }

        val normalizedPhone = normalizePhoneNumber(rawPhone)
        val user = appDao.getUserByPhone(normalizedPhone)
            ?: return Result.failure(IllegalArgumentException("No account found for this phone number."))

        val verified = SecurityHasher.verifyPasscode(
            passcode = passcode,
            saltBase64 = user.passwordSalt,
            expectedHashBase64 = user.passwordHash
        )
        if (!verified) {
            return Result.failure(IllegalArgumentException("Incorrect passcode. Please try again."))
        }

        preferencesRepository.setActiveUserId(user.id)
        return Result.success(user)
    }

    suspend fun logout() {
        preferencesRepository.clearSessionOnly()
    }

    suspend fun deleteAccountAndAllData(userId: Long) {
        appDao.deleteAccountAndAllData(userId)
        preferencesRepository.clearAllPreferences()
    }
}
