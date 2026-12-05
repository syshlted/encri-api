package com.systemhalted.encri.client.device

import android.app.Activity
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.systemhalted.encri.client.Availability
import com.systemhalted.encri.client.ConnectResult
import com.systemhalted.encri.client.Encri
import com.systemhalted.encri.client.EncriConnection
import com.systemhalted.encri.client.EncriResult
import com.systemhalted.encri.client.EncriSession
import com.systemhalted.encri.client.Right
import com.systemhalted.encri.client.SessionOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue

/**
 * The person at the phone, for the tests against encri (L13): connects this app to encri, and answers encri's unlock
 * and consent screens through [EncriScreens] with the vault's passphrase, the instrumentation argument
 * `encriPassphrase`. Each app that runs these tests is a different app to encri, with a grant and a lease of its own
 * (L29).
 */
internal object TheUser {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    val context: Context = instrumentation.targetContext
    val passphrase: String? = InstrumentationRegistry.getArguments().getString("encriPassphrase")
    private val screens = EncriScreens(instrumentation)

    val ALL_RIGHTS = setOf(Right.READ, Right.WRITE, Right.CREATE, Right.DELETE, Right.MOVE)

    /** A connection to the encri installed here; without encri the test skips, which is what CI sees. */
    fun connect(): EncriConnection {
        assumeTrue("encri is not installed here", Encri.availability(context) != Availability.NotInstalled)
        return when (val connected = blocking { Encri.connect(context) }) {
            is ConnectResult.Connected -> connected.connection
            else -> throw AssertionError("not connected to encri: $connected")
        }
    }

    /** A session with every right, asking the user, that is encri's screens pressed by [screens], for what it needs. */
    fun openSession(connection: EncriConnection): EncriSession {
        repeat(ATTEMPTS) {
            when (val outcome = blocking { connection.openSession() }) {
                is SessionOutcome.Opened -> {
                    if (outcome.session.grant.rights == ALL_RIGHTS) return outcome.session
                    outcome.session.close()
                    authorize()
                }

                SessionOutcome.Locked -> {
                    unlock()
                }

                SessionOutcome.NotAuthorized, SessionOutcome.AccessOff -> {
                    authorize()
                }

                is SessionOutcome.Failed -> {
                    throw AssertionError("encri would not open a session: $outcome")
                }
            }
        }
        throw AssertionError("no session after $ATTEMPTS tries")
    }

    /** Unlocks the vault for this app, on encri's screen, which gives this app a lease and no other app one (L29). */
    fun unlock() {
        val typed = needPassphrase()
        ResultHost.start(context, requireNotNull(Encri.unlockIntent(context)))
        screens.unlockWith(typed)
        val answer = requireNotNull(ResultHost.awaitAnswer(ANSWER_SECONDS)) { "encri's unlock screen never answered" }
        assertEquals("the vault did not unlock", Activity.RESULT_OK, answer.resultCode)
    }

    /** Lets this app into the whole vault with every right, unlocking on the way if encri asks. */
    fun authorize() {
        ResultHost.start(context, requireNotNull(Encri.authorizationIntent(context, ALL_RIGHTS)))
        while (true) {
            when (
                screens.whichOf(
                    EncriScreens.UNLOCK_THE_VAULT,
                    EncriScreens.TURN_ACCESS_ON,
                    EncriScreens.ALLOW_THE_WHOLE_VAULT,
                )
            ) {
                EncriScreens.UNLOCK_THE_VAULT -> {
                    val typed = needPassphrase()
                    screens.press(EncriScreens.UNLOCK_THE_VAULT)
                    screens.unlockWith(typed)
                }

                EncriScreens.TURN_ACCESS_ON -> {
                    screens.press(EncriScreens.TURN_ACCESS_ON)
                }

                else -> {
                    screens.press(EncriScreens.ALLOW_THE_WHOLE_VAULT)
                    break
                }
            }
        }
        val answer =
            requireNotNull(ResultHost.awaitAnswer(ANSWER_SECONDS)) { "encri's consent screen never answered" }
        assertEquals(ALL_RIGHTS, Encri.authorizationResult(answer.resultCode, answer.data))
    }

    private fun needPassphrase(): String {
        assumeTrue("encri's vault needs unlocking, and no encriPassphrase was given", passphrase != null)
        return requireNotNull(passphrase)
    }

    private const val ATTEMPTS = 4
    private const val ANSWER_SECONDS = 60L
}

internal fun <T> ok(result: EncriResult<T>): T =
    when (result) {
        is EncriResult.Ok -> result.value
        is EncriResult.Failed -> throw AssertionError("failed: $result")
    }

internal fun <T> blocking(block: suspend CoroutineScope.() -> T): T = runBlocking { withTimeout(TIMEOUT_MILLIS, block) }

private const val TIMEOUT_MILLIS = 60_000L
