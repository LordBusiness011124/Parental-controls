package com.hackathon.parentalcontrols.data.auth

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinAuthenticatorTest {
    private class MemoryStorage : PinStorage {
        var record: PinRecord? = null
        override suspend fun read() = record
        override suspend fun write(record: PinRecord) { this.record = record }
    }

    private var now = 1_000_000L
    private val storage = MemoryStorage()
    // Low iteration count keeps tests fast; production default is DEFAULT_ITERATIONS.
    private val auth = PinAuthenticator(storage, clock = { now }, iterations = 1_000)

    @Test fun correctPinSucceeds() = runTest {
        auth.setPin("2468")
        assertEquals(PinResult.Success, auth.verify("2468"))
    }

    @Test fun wrongPinFails() = runTest {
        auth.setPin("2468")
        assertTrue(auth.verify("1111") is PinResult.Wrong)
    }

    @Test fun noPinSet() = runTest {
        assertEquals(PinResult.NotSet, auth.verify("1234"))
        assertFalse(auth.isPinSet())
    }

    @Test fun plaintextIsNotStoredAndSaltsDiffer() = runTest {
        auth.setPin("2468")
        val first = storage.record!!
        assertFalse(first.hash.decodeToString().contains("2468"))
        auth.setPin("2468")
        assertNotEquals(first.salt.toList(), storage.record!!.salt.toList())
    }

    @Test fun lockoutStartsAfterFreeAttemptsAndBlocksCorrectPin() = runTest {
        auth.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS) {
            assertEquals(0L, (auth.verify("0000") as PinResult.Wrong).lockedUntilMillis)
        }
        val locked = auth.verify("0000") as PinResult.Wrong
        assertEquals(now + 30_000, locked.lockedUntilMillis)
        assertTrue(auth.verify("2468") is PinResult.Locked)
        now += 30_001
        assertEquals(PinResult.Success, auth.verify("2468"))
    }

    @Test fun lockoutSurvivesRestartBecauseItIsPersisted() = runTest {
        auth.setPin("2468")
        repeat(PinAuthenticator.FREE_ATTEMPTS + 1) { auth.verify("0000") }
        val restarted = PinAuthenticator(storage, clock = { now }, iterations = 1_000)
        assertTrue(restarted.verify("2468") is PinResult.Locked)
    }

    @Test fun successResetsFailureCounter() = runTest {
        auth.setPin("2468")
        repeat(2) { auth.verify("0000") }
        auth.verify("2468")
        assertEquals(0, storage.record!!.failedAttempts)
    }

    @Test fun lockoutDoublesAndIsCapped() {
        assertEquals(0L, PinAuthenticator.lockoutMillis(4))
        assertEquals(30_000L, PinAuthenticator.lockoutMillis(5))
        assertEquals(60_000L, PinAuthenticator.lockoutMillis(6))
        assertEquals(3_600_000L, PinAuthenticator.lockoutMillis(100))
    }

    @Test fun formatValidation() {
        assertTrue(PinAuthenticator.isValidFormat("1234"))
        assertFalse(PinAuthenticator.isValidFormat("123"))
        assertFalse(PinAuthenticator.isValidFormat("123456789"))
        assertFalse(PinAuthenticator.isValidFormat("12a4"))
    }
}
