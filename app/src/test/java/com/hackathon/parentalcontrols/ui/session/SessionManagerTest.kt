package com.hackathon.parentalcontrols.ui.session

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionManagerTest {
    private var t = 0L
    private val session = SessionManager({ t }, inactivityTimeoutMillis = 1_000)

    @Test fun startsInChildMode() = assertEquals(Mode.CHILD, session.mode.value)

    @Test fun relocksAfterInactivity() {
        session.enterParentMode()
        t = 999; session.checkInactivity()
        assertEquals(Mode.PARENT, session.mode.value)
        t = 1_000; session.checkInactivity()
        assertEquals(Mode.CHILD, session.mode.value)
    }

    @Test fun interactionExtendsSession() {
        session.enterParentMode()
        t = 900; session.onUserInteraction()
        t = 1_800; session.checkInactivity()
        assertEquals(Mode.PARENT, session.mode.value)
    }

    @Test fun interactionInChildModeNeverUnlocks() {
        session.onUserInteraction(); session.checkInactivity()
        assertEquals(Mode.CHILD, session.mode.value)
    }
}
