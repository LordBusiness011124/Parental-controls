package com.hackathon.parentalcontrols.data.auth

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Persisted PIN verifier plus throttle state. Never contains the plaintext PIN. */
data class PinRecord(
    val salt: ByteArray,
    val hash: ByteArray,
    val iterations: Int,
    val failedAttempts: Int = 0,
    /** Wall-clock epoch millis. Wall clock is used because it survives reboot; see limitations. */
    val lockedUntilMillis: Long = 0L,
)

interface PinStorage {
    suspend fun read(): PinRecord?
    suspend fun write(record: PinRecord)
}

sealed interface PinResult {
    data object Success : PinResult
    data class Wrong(val failedAttempts: Int, val lockedUntilMillis: Long) : PinResult
    data class Locked(val lockedUntilMillis: Long) : PinResult
    data object NotSet : PinResult
}

/**
 * PBKDF2-HMAC-SHA256 with a random per-install salt (vetted slow hash available on all API 29+
 * devices) and persisted attempt throttling. There is deliberately no reset path: a forgotten PIN
 * requires clearing app data, which also removes the profile and policies.
 */
class PinAuthenticator(
    private val storage: PinStorage,
    private val clock: () -> Long = System::currentTimeMillis,
    private val iterations: Int = DEFAULT_ITERATIONS,
    private val random: SecureRandom = SecureRandom(),
) {
    suspend fun isPinSet(): Boolean = storage.read() != null

    suspend fun setPin(pin: String) {
        require(isValidFormat(pin)) { "PIN must be $MIN_LENGTH-$MAX_LENGTH digits" }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        storage.write(PinRecord(salt, derive(pin, salt, iterations), iterations))
    }

    suspend fun verify(pin: String): PinResult {
        val record = storage.read() ?: return PinResult.NotSet
        val now = clock()
        if (now < record.lockedUntilMillis) return PinResult.Locked(record.lockedUntilMillis)

        val matches = isValidFormat(pin) &&
            MessageDigest.isEqual(derive(pin, record.salt, record.iterations), record.hash)
        if (matches) {
            if (record.failedAttempts != 0 || record.lockedUntilMillis != 0L) {
                storage.write(record.copy(failedAttempts = 0, lockedUntilMillis = 0L))
            }
            return PinResult.Success
        }
        val failures = record.failedAttempts + 1
        val lockedUntil = now + lockoutMillis(failures)
        storage.write(record.copy(failedAttempts = failures, lockedUntilMillis = if (lockedUntil > now) lockedUntil else 0L))
        return PinResult.Wrong(failures, if (lockedUntil > now) lockedUntil else 0L)
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val MIN_LENGTH = 4
        const val MAX_LENGTH = 8
        const val DEFAULT_ITERATIONS = 210_000
        private const val SALT_BYTES = 16
        private const val KEY_BITS = 256
        const val FREE_ATTEMPTS = 4

        fun isValidFormat(pin: String) = pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it in '0'..'9' }

        /** No delay for the first [FREE_ATTEMPTS] failures, then 30s doubling, capped at 1 hour. */
        fun lockoutMillis(failedAttempts: Int): Long {
            if (failedAttempts <= FREE_ATTEMPTS) return 0L
            val doublings = (failedAttempts - FREE_ATTEMPTS - 1).coerceAtMost(7)
            return (30_000L shl doublings).coerceAtMost(3_600_000L)
        }
    }
}
