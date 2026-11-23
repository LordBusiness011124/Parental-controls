package com.hackathon.parentalcontrols.data.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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
    /** Wall-clock deadline, kept only as a fallback across reboots (the wall clock can be changed). */
    val lockedUntilMillis: Long = 0L,
    /** Monotonic time the lock started and how long it lasts; immune to wall-clock changes within a boot. */
    val lockStartElapsed: Long = 0L,
    val lockDurationMillis: Long = 0L,
    val lockBootCount: Int = -1,
)

interface PinStorage {
    suspend fun read(): PinRecord?
    suspend fun write(record: PinRecord)
}

/** Time sources for lockout. Elapsed time does not move when the user edits the date or time. */
interface TimeSource {
    fun wallMillis(): Long
    fun elapsedMillis(): Long
    /** Increments on every reboot, so a lock can tell whether the monotonic clock is still comparable. */
    fun bootCount(): Int
}

sealed interface PinResult {
    data object Success : PinResult
    data class Wrong(val failedAttempts: Int, val lockedUntilMillis: Long) : PinResult
    data class Locked(val lockedUntilMillis: Long) : PinResult
    data object NotSet : PinResult
}

/**
 * PBKDF2-HMAC-SHA256 with a random per-install salt and persisted, clock-tamper-resistant throttling.
 * Verification is serialized so parallel guesses cannot all read the same failure count. There is
 * deliberately no reset path: a forgotten PIN requires clearing app data, which also removes the profile.
 */
class PinAuthenticator(
    private val storage: PinStorage,
    private val time: TimeSource = DefaultTimeSource,
    private val iterations: Int = DEFAULT_ITERATIONS,
    private val random: SecureRandom = SecureRandom(),
) {
    private val lock = Mutex()

    suspend fun isPinSet(): Boolean = storage.read() != null

    suspend fun setPin(pin: String) = lock.withLock {
        require(isValidFormat(pin)) { "PIN must be $MIN_LENGTH-$MAX_LENGTH digits" }
        // Never replace an existing PIN here; changing it must go through verification first.
        check(storage.read() == null) { "A PIN is already set" }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        storage.write(PinRecord(salt, derive(pin, salt, iterations), iterations))
    }

    suspend fun verify(pin: String): PinResult = lock.withLock {
        val record = storage.read() ?: return@withLock PinResult.NotSet
        val remaining = remainingLock(record)
        if (remaining > 0) return@withLock PinResult.Locked(time.wallMillis() + remaining)

        val matches = isValidFormat(pin) &&
            MessageDigest.isEqual(derive(pin, record.salt, record.iterations), record.hash)
        if (matches) {
            if (record.failedAttempts != 0 || record.lockDurationMillis != 0L) {
                storage.write(record.copy(failedAttempts = 0, lockedUntilMillis = 0L, lockDurationMillis = 0L, lockStartElapsed = 0L, lockBootCount = -1))
            }
            return@withLock PinResult.Success
        }
        val failures = record.failedAttempts + 1
        val duration = lockoutMillis(failures)
        val wall = time.wallMillis()
        storage.write(record.copy(
            failedAttempts = failures,
            lockedUntilMillis = if (duration > 0) wall + duration else 0L,
            lockStartElapsed = time.elapsedMillis(), lockDurationMillis = duration, lockBootCount = time.bootCount(),
        ))
        PinResult.Wrong(failures, if (duration > 0) wall + duration else 0L)
    }

    /** Milliseconds of lockout left. Within one boot only the monotonic clock counts; after a reboot the wall clock is a fallback. */
    private fun remainingLock(r: PinRecord): Long {
        val duration = r.lockDurationMillis
        if (duration <= 0L) return 0L
        if (time.bootCount() == r.lockBootCount) {
            return (duration - (time.elapsedMillis() - r.lockStartElapsed)).coerceIn(0L, duration)
        }
        // Rebooted: monotonic time restarted. If the wall clock now reads earlier than when the lock began, assume tampering and keep the full lock.
        val wall = time.wallMillis()
        val wallStart = r.lockedUntilMillis - duration
        return if (wall < wallStart) duration else (r.lockedUntilMillis - wall).coerceIn(0L, duration)
    }

    /** 210,000 PBKDF2 rounds: CPU-heavy, so it must never run on the main thread (it froze the UI on slow devices). */
    private suspend fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    object DefaultTimeSource : TimeSource {
        override fun wallMillis() = System.currentTimeMillis()
        override fun elapsedMillis() = android.os.SystemClock.elapsedRealtime()
        override fun bootCount() = 0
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
