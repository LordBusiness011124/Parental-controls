package com.hackathon.parentalcontrols.data.auth

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class PinAuthenticatorTest {
    private class MemoryStorage : PinStorage {
        @Volatile var record: PinRecord? = null
        var writes = 0
        override suspend fun read() = record
        override suspend fun write(record: PinRecord) { this.record = record; writes++ }
    }

    private class FakeTime(var wall: Long = 1_000_000L, var elapsed: Long = 50_000L, var boot: Int = 7) : TimeSource {
        override fun wallMillis() = wall
        override fun elapsedMillis() = elapsed
        override fun bootCount() = boot
        fun advance(ms: Long) { wall += ms; elapsed += ms }
    }

    private val time = FakeTime()
    private val storage = MemoryStorage()
    // Low iteration count keeps tests fast; production default is DEFAULT_ITERATIONS.
    private fun auth(s: PinStorage = storage) = PinAuthenticator(s, time, iterations = 1_000)

    @Test fun correctPinSucceeds() = runTest { val a = auth(); a.setPin("2468"); assertEquals(PinResult.Success, a.verify("2468")) }

    @Test fun wrongPinFails() = runTest { val a = auth(); a.setPin("2468"); assertTrue(a.verify("1111") is PinResult.Wrong) }

    @Test fun noPinSet() = runTest { val a = auth(); assertEquals(PinResult.NotSet, a.verify("1234")); assertFalse(a.isPinSet()) }

    @Test fun plaintextIsNotStored() = runTest {
        auth().setPin("2468")
        assertFalse(storage.record!!.hash.decodeToString().contains("2468"))
    }

    @Test fun anExistingPinCanNeverBeOverwrittenBySetPin() = runTest {
        val a = auth(); a.setPin("2468")
        assertThrows(IllegalStateException::class.java) { runBlocking { a.setPin("9999") } }
        assertEquals(PinResult.Success, a.verify("2468"))
    }

    @Test fun lockoutStartsAfterFreeAttemptsAndBlocksCorrectPin() = runTest {
        val a = auth(); a.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS) { assertEquals(0L, (a.verify("0000") as PinResult.Wrong).lockedUntilMillis) }
        val locked = a.verify("0000") as PinResult.Wrong
        assertEquals(time.wall + 30_000, locked.lockedUntilMillis)
        assertTrue(a.verify("2468") is PinResult.Locked)
        time.advance(30_001)
        assertEquals(PinResult.Success, a.verify("2468"))
    }

    @Test fun lockoutSurvivesRestartBecauseItIsPersisted() = runTest {
        val a = auth(); a.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS + 1) { a.verify("0000") }
        assertTrue(auth().verify("2468") is PinResult.Locked)
    }

    @Test fun changingTheWallClockForwardDoesNotShortenALock() = runTest {
        val a = auth(); a.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS + 1) { a.verify("0000") }
        time.wall += 3_600_000          // child sets the date ahead; monotonic time did not move
        assertTrue(a.verify("2468") is PinResult.Locked)
    }

    @Test fun changingTheWallClockBackwardDoesNotExtendOrBreakTheLock() = runTest {
        val a = auth(); a.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS + 1) { a.verify("0000") }
        time.wall -= 3_600_000; time.elapsed += 31_000
        assertEquals("the real 30 seconds have passed", PinResult.Success, a.verify("2468"))
    }

    @Test fun afterRebootAClockSetBackwardsKeepsTheFullLock() = runTest {
        val a = auth(); a.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS + 1) { a.verify("0000") }
        time.boot += 1; time.elapsed = 1_000; time.wall -= 86_400_000   // reboot and set the date back a day
        assertTrue(a.verify("2468") is PinResult.Locked)
    }

    @Test fun afterRebootTheWallClockDeadlineStillApplies() = runTest {
        val a = auth(); a.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS + 1) { a.verify("0000") }
        time.boot += 1; time.elapsed = 1_000; time.wall += 10_000
        assertTrue(a.verify("2468") is PinResult.Locked)
        time.wall += 25_000
        assertEquals(PinResult.Success, a.verify("2468"))
    }

    @Test fun parallelGuessesCannotSlipPastTheLockout() = runBlocking {
        val a = auth(); a.setPin("2468")
        val results = (1..8).map { async(kotlinx.coroutines.Dispatchers.Default) { a.verify("0000") } }.awaitAll()
        // Serialized: exactly 4 free guesses + the 5th that triggers the lock; the other 3 must be refused, not evaluated.
        assertEquals(PinAuthenticator.FREE_ATTEMPTS + 1, storage.record!!.failedAttempts)
        assertEquals(PinAuthenticator.FREE_ATTEMPTS + 1, results.count { it is PinResult.Wrong })
        assertEquals(3, results.count { it is PinResult.Locked })
    }

    @Test fun successResetsFailureCounter() = runTest {
        val a = auth(); a.setPin("2468"); repeat(2) { a.verify("0000") }; a.verify("2468")
        assertEquals(0, storage.record!!.failedAttempts)
    }

    @Test fun lockoutDoublesAndIsCapped() {
        assertEquals(0L, PinAuthenticator.lockoutMillis(4)); assertEquals(30_000L, PinAuthenticator.lockoutMillis(5))
        assertEquals(60_000L, PinAuthenticator.lockoutMillis(6)); assertEquals(3_600_000L, PinAuthenticator.lockoutMillis(100))
    }

    @Test fun formatValidation() {
        assertTrue(PinAuthenticator.isValidFormat("1234")); assertFalse(PinAuthenticator.isValidFormat("123"))
        assertFalse(PinAuthenticator.isValidFormat("123456789")); assertFalse(PinAuthenticator.isValidFormat("12a4"))
    }
}
