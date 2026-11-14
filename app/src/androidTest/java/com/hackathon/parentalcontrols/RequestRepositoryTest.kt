package com.hackathon.parentalcontrols

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hackathon.parentalcontrols.data.db.AppDatabase
import com.hackathon.parentalcontrols.data.db.RoomProfileRepository
import com.hackathon.parentalcontrols.data.db.RoomRequestRepository
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.requests.RequestStatus
import com.hackathon.parentalcontrols.domain.requests.SubmitResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RequestRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: RoomRequestRepository
    private var t = 1_000L
    private var childId = 0L

    @Before fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
        repo = RoomRequestRepository(db) { t++ }
        childId = RoomProfileRepository(db.childProfileDao()).createProfile("Kid", AgeBand.AGE_13_15).id
    }

    @After fun tearDown() = db.close()

    @Test fun repeatedAndConcurrentSubmitsCreateOnePendingRequest() = runBlocking {
        val results = (1..10).map { async(kotlinx.coroutines.Dispatchers.IO) { repo.submit(childId, "a.b", "please") } }.awaitAll()
        assertEquals(1, results.count { it is SubmitResult.Created })
        assertEquals(1, repo.observePending(childId).first().size)
    }

    @Test fun differentAppsAreSeparateRequests() = runBlocking {
        repo.submit(childId, "a.b", ""); repo.submit(childId, "c.d", "")
        assertEquals(2, repo.observePending(childId).first().size)
    }

    @Test fun approveWithLimitWritesRequestPolicyAndAuditTogether() = runBlocking {
        val id = (repo.submit(childId, "a.b", "r") as SubmitResult.Created).id
        val p = repo.decide(id, PolicyDecision.APPROVED_WITH_LIMIT, 30, " ok ", "asm@abc")
        assertEquals(1, p.revision); assertEquals(30, p.dailyLimitMinutes)
        val req = repo.observeRequests(childId).first().single()
        assertEquals(RequestStatus.APPROVED_WITH_CONDITIONS, req.status); assertEquals("ok", req.decisionNote)
        assertEquals("Approved with daily limit: 30 min/day", repo.observeAudits().first().single().newPolicy)
        assertEquals("asm@abc", repo.observeAudits().first().single().assessmentId)
        assertTrue(repo.observePending(childId).first().isEmpty())
    }

    @Test fun decidingTwiceFailsAndLeavesStateUnchanged() = runBlocking {
        val id = (repo.submit(childId, "a.b", "") as SubmitResult.Created).id
        repo.decide(id, PolicyDecision.DENIED, null, null, null)
        assertThrows(IllegalStateException::class.java) { runBlocking { repo.decide(id, PolicyDecision.APPROVED, null, null, null) } }
        assertEquals(PolicyDecision.DENIED, repo.observePolicies(childId).first().single().decision)
        assertEquals(1, repo.observeAudits().first().size)
    }

    @Test fun denialCanBeRevisedWithAuditedHistoryPreserved() = runBlocking {
        val id = (repo.submit(childId, "a.b", "") as SubmitResult.Created).id
        repo.decide(id, PolicyDecision.DENIED, null, "no", null)
        val revised = repo.changePolicy(childId, "a.b", PolicyDecision.APPROVED, null, null)
        assertEquals(2, revised.revision)
        val audits = repo.observeAudits().first()
        assertEquals(2, audits.size)
        assertEquals("Denied", audits.first().oldPolicy)
        // original request record is not rewritten
        assertEquals(RequestStatus.DENIED, repo.observeRequests(childId).first().single().status)
    }

    @Test fun newRequestAllowedAfterDecision() = runBlocking {
        val id = (repo.submit(childId, "a.b", "") as SubmitResult.Created).id
        repo.decide(id, PolicyDecision.DENIED, null, null, null)
        assertTrue(repo.submit(childId, "a.b", "again") is SubmitResult.Created)
    }

    @Test fun invalidLimitIsRejectedBeforeAnyWrite() = runBlocking {
        val id = (repo.submit(childId, "a.b", "") as SubmitResult.Created).id
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.decide(id, PolicyDecision.APPROVED_WITH_LIMIT, 0, null, null) } }
        assertEquals(RequestStatus.PENDING, repo.observeRequests(childId).first().single().status)
        assertTrue(repo.observeAudits().first().isEmpty())
    }
}
