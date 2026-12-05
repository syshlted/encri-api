package com.systemhalted.encri.client.device

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.systemhalted.encri.client.EncriResult
import com.systemhalted.encri.client.EncriSession
import com.systemhalted.encri.client.Failure
import com.systemhalted.encri.client.SessionOutcome
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * One app's lease neither opens the vault for another app nor ends at another app's lock (L29, encri D150).
 *
 * **Two apps**: this test APK, and the same APK built again as [ANOTHER_APP] with `-PdeviceTestPackage`, a second
 * package and uid to encri. **Three runs, in order**, which `scripts/device/run-device-tests.sh` makes:
 * `AgainstEncriTest` in this app, which leaves it holding a lease;
 * [anotherAppsLeaseOpensNothingHereAndALockHereEndsOnlyThisAppsOwn] in the other app; and
 * [thisAppsLeaseOutlivesAnotherAppsLock] here again, the witness that the vault was open for this app all through the
 * other's run. Each method skips in the wrong app, and both skip without encri.
 *
 * **What it leaves**: a grant for the other app, as `AgainstEncriTest` leaves one for this.
 */
@RunWith(AndroidJUnit4::class)
class LeasesAcrossAppsTest {
    @Test
    fun anotherAppsLeaseOpensNothingHereAndALockHereEndsOnlyThisAppsOwn() {
        assumeTrue("run in $ANOTHER_APP only", TheUser.context.packageName == ANOTHER_APP)
        val connection = TheUser.connect()
        try {
            TheUser.authorize()
            // A consent that unlocked on the way gave this app a lease (encri D150); its lock leaves the first app's.
            (blocking { connection.openSession() } as? SessionOutcome.Opened)?.session?.lockAndClose()
            assertEquals(
                "the first app's lease opened the vault for this one",
                SessionOutcome.Locked,
                blocking { connection.openSession() },
            )
            TheUser.unlock()
            val opened = blocking { connection.openSession() }
            val session = (opened as? SessionOutcome.Opened)?.session ?: throw AssertionError("not open: $opened")
            ok(blocking { session.stat(session.grant.scope.id) })
            ok(blocking { session.lock() })
            assertEquals(
                Failure.LOCKED,
                (blocking { session.stat(session.grant.scope.id) } as EncriResult.Failed).failure,
            )
            session.close()
        } finally {
            connection.close()
        }
    }

    @Test
    fun thisAppsLeaseOutlivesAnotherAppsLock() {
        assumeTrue("run in the first app only", TheUser.context.packageName != ANOTHER_APP)
        val connection = TheUser.connect()
        try {
            val opened = blocking { connection.openSession() }
            val session =
                (opened as? SessionOutcome.Opened)?.session
                    ?: throw AssertionError("this app's lease ended with another app's: $opened")
            ok(blocking { session.stat(session.grant.scope.id) })
            session.close()
        } finally {
            connection.close()
        }
    }

    private fun EncriSession.lockAndClose() {
        ok(blocking { lock() })
        close()
    }

    companion object {
        /** The second app's package; the script builds and runs it under this name. */
        const val ANOTHER_APP = "com.systemhalted.encri.client.test.another"
    }
}
