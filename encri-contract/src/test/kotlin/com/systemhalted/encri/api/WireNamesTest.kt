package com.systemhalted.encri.api

import android.os.IBinder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * The names an installed client has already compiled in (L2, L11). Each assertion is a value that
 * cannot change once the contract has shipped, so a failure here is never fixed by updating the
 * expected value: it is fixed by putting the contract back.
 */
class WireNamesTest {
    @Test
    fun `each interface token is the interface's full name`() {
        assertEquals("com.systemhalted.encri.api.IEncriService", IEncriService.DESCRIPTOR)
        assertEquals("com.systemhalted.encri.api.IEncriSession", IEncriSession.DESCRIPTOR)
        assertEquals("com.systemhalted.encri.api.IVaultListener", IVaultListener.DESCRIPTOR)
        assertEquals("com.systemhalted.encri.api.IWriteListener", IWriteListener.DESCRIPTOR)
        assertEquals("com.systemhalted.encri.api.IThumbnailListener", IThumbnailListener.DESCRIPTOR)
        assertEquals("com.systemhalted.encri.api.IEncriBackup", IEncriBackup.DESCRIPTOR)
        assertEquals("com.systemhalted.encri.api.IBackupFolder", IBackupFolder.DESCRIPTOR)
        assertEquals("com.systemhalted.encri.api.IBackupListener", IBackupListener.DESCRIPTOR)
    }

    @Test
    fun `asking for the version is transaction 1`() {
        assertEquals(IBinder.FIRST_CALL_TRANSACTION, IEncriService.Stub.TRANSACTION_contractVersion)
    }

    @Test
    fun `the service's methods are where they were`() {
        assertEquals(
            listOf("contractVersion", "openSession", "openBackup"),
            positions(IEncriService.Stub::class.java),
        )
    }

    @Test
    fun `the session's methods are where they were`() {
        assertEquals(
            listOf(
                "grant",
                "stat",
                "list",
                "measure",
                "openRead",
                "openWrite",
                "create",
                "rename",
                "move",
                "delete",
                "setTimes",
                "requestThumbnail",
                "cancelThumbnail",
                "handOff",
                "revokeHandoffs",
                "space",
                "lock",
                "end",
                "handOffNamed",
                "renew",
            ),
            positions(IEncriSession.Stub::class.java),
        )
    }

    @Test
    fun `the listeners' methods are where they were`() {
        assertEquals(listOf("onStateChanged", "onFolderChanged"), positions(IVaultListener.Stub::class.java))
        assertEquals(listOf("onWriteFinished"), positions(IWriteListener.Stub::class.java))
        assertEquals(listOf("onThumbnail"), positions(IThumbnailListener.Stub::class.java))
        assertEquals(listOf("onRunProgress", "onRunFinished"), positions(IBackupListener.Stub::class.java))
    }

    @Test
    fun `the backup session's and the folder's methods are where they were`() {
        assertEquals(
            listOf("state", "run", "stop", "stopBackups", "end"),
            positions(IEncriBackup.Stub::class.java),
        )
        assertEquals(
            listOf("list", "openRead", "openWrite", "delete"),
            positions(IBackupFolder.Stub::class.java),
        )
    }

    @Test
    fun `this is the fourth version of the contract`() {
        assertEquals(4, IEncriService.VERSION)
    }

    @Test
    fun `how a lease is asked for and how long it may last`() {
        assertEquals("com.systemhalted.encri.api.extra.LEASE_MINUTES", IEncriService.EXTRA_LEASE_MINUTES)
        assertEquals(15, IEncriService.LEASE_MINUTES_DEFAULT)
        assertEquals(12 * 60, IEncriService.LEASE_MINUTES_MAX)
    }

    @Test
    fun `where the service is and how it is asked`() {
        assertEquals("com.systemhalted.encri", IEncriService.PACKAGE)
        assertEquals("com.systemhalted.encri.api.action.BIND", IEncriService.ACTION_BIND)
        assertEquals("com.systemhalted.encri.api.action.AUTHORIZE", IEncriService.ACTION_AUTHORIZE)
        assertEquals("com.systemhalted.encri.api.extra.RIGHTS", IEncriService.EXTRA_RIGHTS)
        assertEquals("com.systemhalted.encri.action.UNLOCK", IEncriService.ACTION_UNLOCK)
        assertEquals("com.systemhalted.encri.api.action.SAVE_BACKUP_FILE", IEncriService.ACTION_SAVE_BACKUP_FILE)
        assertEquals("com.systemhalted.encri.api.action.RESTORE", IEncriService.ACTION_RESTORE)
        assertEquals("vnd.android.document/directory", IEncriService.MIME_TYPE_FOLDER)
    }

    @Test
    fun `how the backup app is asked and told`() {
        assertEquals("com.systemhalted.encri.api.action.SET_UP_BACKUP", IEncriService.ACTION_SET_UP_BACKUP)
        assertEquals("com.systemhalted.encri.api.extra.BACKUP_FOLDER", IEncriService.EXTRA_BACKUP_FOLDER)
        assertEquals(
            "com.systemhalted.encri.api.extra.BACKUP_FOLDER_AUTHORITY",
            IEncriService.EXTRA_BACKUP_FOLDER_AUTHORITY,
        )
        assertEquals("com.systemhalted.encri.api.extra.BACKUP_SET_UP", IEncriService.EXTRA_BACKUP_SET_UP)
        assertEquals("com.systemhalted.encri.api.action.VAULT_UNLOCKED", IEncriService.ACTION_VAULT_UNLOCKED)
        assertEquals(listOf(1, 2), listOf(IEncriService.BACKUP_CREATED, IEncriService.BACKUP_RECONNECTED))
        assertEquals(
            (1..8).toList(),
            listOf(
                IEncriService.RUN_WRITTEN,
                IEncriService.RUN_UNCHANGED,
                IEncriService.RUN_LANDED,
                IEncriService.RUN_STOPPED,
                IEncriService.RUN_WRONG_FOLDER,
                IEncriService.RUN_VAULT_CHANGED,
                IEncriService.RUN_VAULT_INCONSISTENT,
                IEncriService.RUN_SETTINGS_UNREADABLE,
            ),
        )
        assertEquals(listOf(1, 2), listOf(IEncriService.PHASE_PREPARING, IEncriService.PHASE_COPYING))
    }

    @Test
    fun `the rights are distinct bits`() {
        val rights =
            listOf(
                IEncriService.RIGHT_READ,
                IEncriService.RIGHT_WRITE,
                IEncriService.RIGHT_CREATE,
                IEncriService.RIGHT_DELETE,
                IEncriService.RIGHT_MOVE,
            )
        assertEquals(listOf(1, 2, 4, 8, 16), rights)
    }

    @Test
    fun `no status is 0, because 0 is what an older encri answers`() {
        val statuses =
            listOf(
                IEncriService.STATUS_OK,
                IEncriService.STATUS_LOCKED,
                IEncriService.STATUS_NOT_AUTHORIZED,
                IEncriService.STATUS_ACCESS_OFF,
                IEncriService.STATUS_NOT_FOUND,
                IEncriService.STATUS_NAME_TAKEN,
                IEncriService.STATUS_INVALID,
                IEncriService.STATUS_NO_SPACE,
                IEncriService.STATUS_UNSUPPORTED,
                IEncriService.STATUS_FAILED,
                IEncriService.STATUS_ENDED,
                IEncriService.STATUS_CANCELLED,
                IEncriService.STATUS_BUSY,
            )
        assertEquals((1..13).toList(), statuses)
        assertEquals(
            listOf(1, 2, 3),
            listOf(IEncriService.STATE_LOCKED, IEncriService.STATE_UNLOCKED, IEncriService.STATE_ENDED),
        )
        assertEquals(1, IEncriService.FLAG_FREE_NAME)
    }

    /**
     * Each method's name, in the order of its transaction code. The aidl tool numbers methods by their
     * position in the file, so this is the file's order as the wire sees it.
     */
    private fun positions(stub: Class<*>): List<String> =
        stub.declaredFields
            .filter { it.name.startsWith(PREFIX) && it.type == Int::class.javaPrimitiveType }
            .map { field ->
                field.isAccessible = true
                field.getInt(null) to field.name.removePrefix(PREFIX)
            }.sortedBy { it.first }
            .also { codes ->
                assertEquals(
                    (0 until codes.size).map { IBinder.FIRST_CALL_TRANSACTION + it },
                    codes.map { it.first },
                    "transaction codes must be contiguous from FIRST_CALL_TRANSACTION",
                )
            }.map { it.second }

    private companion object {
        const val PREFIX = "TRANSACTION_"
    }
}
