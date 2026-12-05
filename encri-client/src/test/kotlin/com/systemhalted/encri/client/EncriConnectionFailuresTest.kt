package com.systemhalted.encri.client

import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.content.pm.SigningInfo
import android.os.Looper
import android.os.RemoteException
import com.systemhalted.encri.api.IEncriService
import com.systemhalted.encri.api.SessionResult
import com.systemhalted.encri.client.internal.sha256Hex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowSigningInfo

/**
 * Trust at API 28 and above, where encri's certificates come from its signing history, and every way a
 * connection or a session does not happen (L12).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EncriConnectionFailuresTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `a pinned certificate is read from encri's signing history`() {
        installEncri(context, ENCRI)
        assertEquals(Availability.Ready, Encri.availability(context, EncriTrust.alsoTrusting(digest(ENCRI))))
        assertEquals(Availability.NotTrusted(digest(ENCRI)), Encri.availability(context))
    }

    @Test
    fun `a certificate encri rotated away from is still encri's`() {
        installEncri(context, ENCRI, rotatedFrom = OLD_ENCRI)
        assertEquals(Availability.Ready, Encri.availability(context, EncriTrust.alsoTrusting(digest(OLD_ENCRI))))
    }

    @Test
    fun `an encri signed by this app's own key is trusted with nothing pinned`() {
        installEncri(context, ENCRI)
        installSelf(ENCRI)
        assertEquals(Availability.Ready, Encri.availability(context))
        val doubting = EncriTrust.alsoTrusting(digest(OLD_ENCRI), sameSigner = false)
        assertEquals(Availability.NotTrusted(digest(ENCRI)), Encri.availability(context, doubting))
    }

    @Test
    fun `a service that cannot be bound is unavailable`() {
        installEncri(context, ENCRI)
        shadowOf(context).declareActionUnbindable(IEncriService.ACTION_BIND)
        assertTrue(connect() is ConnectResult.Unavailable)
    }

    @Test
    fun `a bind refused by the system is unavailable, not a crash`() {
        installEncri(context, ENCRI)
        shadowOf(context).setThrowInBindService(SecurityException("not allowed"))
        assertEquals(ConnectResult.Unavailable("not allowed"), connect())
    }

    @Test
    fun `a connect cancelled while encri starts lets go of the binding`() {
        installEncri(context, ENCRI)
        serveEncri(FakeService())
        val connecting =
            CoroutineScope(Dispatchers.IO).async {
                Encri.connect(context, EncriTrust.alsoTrusting(digest(ENCRI)), Dispatchers.IO)
            }
        // The main looper is not run, so encri's answer to the bind never arrives.
        while (shadowOf(context).boundServiceConnections.isEmpty()) Thread.sleep(POLL_MILLIS)
        runBlocking { connecting.cancelAndJoin() }
        assertEquals(1, shadowOf(context).unboundServiceConnections.size)
    }

    @Test
    fun `an encri older than the client needs is too old`() {
        installEncri(context, ENCRI)
        serveEncri(FakeService(version = -1))
        assertEquals(ConnectResult.TooOld(-1), connect())
    }

    @Test
    fun `every way a session does not open is a failure`() {
        installEncri(context, ENCRI)
        val service = FakeService()
        serveEncri(service)
        val connection = (connect() as ConnectResult.Connected).connection
        assertTrue(connection.isConnected)
        service.opening = { throw RemoteException("gone") }
        assertEquals(Failure.DISCONNECTED, (open(connection) as SessionOutcome.Failed).failure)
        service.opening = { null }
        assertEquals(Failure.FAILED, (open(connection) as SessionOutcome.Failed).failure)
        service.opening = { SessionResult().apply { status = IEncriService.STATUS_OK } }
        assertEquals(Failure.FAILED, (open(connection) as SessionOutcome.Failed).failure)
        service.opening = { refused(IEncriService.STATUS_FAILED) }
        assertEquals(Failure.FAILED, (open(connection) as SessionOutcome.Failed).failure)
        connection.close()
        assertFalse(connection.isConnected)
        assertEquals(Failure.DISCONNECTED, (open(connection) as SessionOutcome.Failed).failure)
        connection.close()
    }

    @Test
    fun `the unlock is asked of encri's own screen`() {
        installEncri(context, ENCRI)
        val unlock: Intent = Encri.unlockIntent(context, trusting())!!
        assertEquals(IEncriService.ACTION_UNLOCK, unlock.action)
        assertEquals(IEncriService.PACKAGE, unlock.`package`)
        assertFalse(unlock.hasExtra(IEncriService.EXTRA_LEASE_MINUTES))
    }

    @Test
    fun `a lease length asked for rides on the unlock, within encri's bounds`() {
        installEncri(context, ENCRI)

        fun asked(minutes: Int) =
            Encri
                .unlockIntent(context, trusting(), leaseMinutes = minutes)!!
                .getIntExtra(IEncriService.EXTRA_LEASE_MINUTES, 0)
        assertEquals(60, asked(60))
        assertEquals(1, asked(0))
        assertEquals(IEncriService.LEASE_MINUTES_MAX, asked(10_000))
    }

    /**
     * Each backup screen is asked of encri's package by the contract's action, and carries nothing: encri
     * reads nothing from the Intent (encri D123), so a client has nothing to put in one.
     */
    @Test
    fun `the backup screens are asked of encri's own package, carrying nothing`() {
        installEncri(context, ENCRI)
        val asked =
            mapOf(
                IEncriService.ACTION_SAVE_BACKUP_FILE to Encri.saveBackupFileIntent(context, trusting())!!,
                IEncriService.ACTION_RESTORE to Encri.restoreIntent(context, trusting())!!,
            )
        asked.forEach { (action, intent) ->
            assertEquals(action, intent.action)
            assertEquals(IEncriService.PACKAGE, intent.`package`)
            assertNull(action, intent.data)
            assertNull(action, intent.extras)
            assertNull(action, intent.component)
        }
    }

    /** Each screen asks the user for something, so none is ever asked of a lookalike, or of nothing (L33). */
    @Test
    fun `no screen is asked of an encri this app does not trust, or of none`() {
        fun screens() =
            listOf(
                Encri.unlockIntent(context),
                Encri.authorizationIntent(context, setOf(Right.READ)),
                Encri.saveBackupFileIntent(context),
                Encri.restoreIntent(context),
            )
        assertEquals(listOf(null, null, null, null), screens())
        installEncri(context, ENCRI)
        assertEquals(listOf(null, null, null, null), screens())
    }

    /** Signs this test's own package with [signature], so `checkSignatures` can compare the two. */
    private fun installSelf(signature: Signature) {
        val info =
            PackageInfo().apply {
                packageName = context.packageName
                @Suppress("DEPRECATION")
                signatures = arrayOf(signature)
                signingInfo =
                    SigningInfo().also { Shadow.extract<ShadowSigningInfo>(it).setSignatures(arrayOf(signature)) }
            }
        shadowOf(context.packageManager).installPackage(info)
    }

    private fun connect(): ConnectResult = onWorker { Encri.connect(context, trusting(), Dispatchers.IO) }

    private fun trusting() = EncriTrust.alsoTrusting(digest(ENCRI))

    private fun open(connection: EncriConnection): SessionOutcome = onWorker { connection.openSession() }

    /** `EncriConnectionTest`'s: a bind's answer arrives on the main looper, which only this thread runs. */
    private fun <T> onWorker(block: suspend () -> T): T {
        val running = CoroutineScope(Dispatchers.IO).async { block() }
        while (!running.isCompleted) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(POLL_MILLIS)
        }
        return runBlocking { running.await() }
    }

    private companion object {
        val ENCRI = Signature(ByteArray(64) { 3 })
        val OLD_ENCRI = Signature(ByteArray(64) { 4 })
        const val POLL_MILLIS = 5L

        fun digest(signature: Signature) = sha256Hex(signature.toByteArray())
    }
}
