# The encri companion protocol

**Draft. Nothing here has shipped, and until it does any of it may change.** After the first release,
methods are only ever added.

encri is an encrypted file vault for Android. Besides the system file picker, it offers a Binder
service that an app can bind to and read the vault through, without the picker and without Android
keeping a record of which document went to which app. The client library in this repository does all
of the below for you, and keeps the AIDL types out of an app's sight. This file is for anyone who
wants to know what it does, or to write a client of their own against `encri-contract`.

The `.aidl` files in [`encri-contract`](encri-contract/src/main/aidl/com/systemhalted/encri/api) are
normative; where they and this page disagree, the `.aidl` files are right.

## Finding encri, and trusting it

- encri's package is `com.systemhalted.encri`. From API 30 an app must declare it in `<queries>` to
  see it; the client library declares it for you.
- **Check encri's signing certificate before binding.** An app named `com.systemhalted.encri` can be
  installed by anybody once encri is not, and a client that binds to it hands it everything it writes.
  Compare the SHA-256 of a certificate in encri's signing history with one you trust, or ask
  `PackageManager.checkSignatures` whether encri is signed by your own key.

## The service

- Bind with action `com.systemhalted.encri.api.action.BIND` and the package set to encri's. Not by
  class name: the class may move.
- The service is `IEncriService`. It is exported with no permission. What stands between an app and the
  vault is the user's permission, given on encri's own screen, and a switch the user controls.

## Versions

- **The first call is `contractVersion()`**, transaction 1. It returns the newest version of this
  contract the installed encri implements. This document describes version 4. A method that came after version 1
  is marked with the version it came in, as `handOffNamed` is (version 2); an encri at version 1 lacks it.
- A version only ever adds methods after the last one. A client may call a method if its version is
  at most what `contractVersion()` returned.
- **Never call a method above that version.** An older encri does not refuse it: the call returns `0`,
  `false` or `null` as though it had worked.
- `contractVersion()` never returns 0 from encri. A 0 means the binder is not encri's service.

## Results

- **Every method returns a parcelable with a `status`**, and `STATUS_OK` is 1. A null result means the
  method was not answered — an older encri that lacks it — and is not success.
- `message` says why, in English, for a developer. Do not show it to a user as it is.
- A parcelable's fields are only ever appended. A reader skips fields a newer writer added and sees
  defaults for fields an older one did not send.

## Sessions

1. `openSession(listener)` with an `IVaultListener`. encri answers, in this order:
   - `STATUS_ACCESS_OFF` — the user turned access for other apps off in encri's settings;
   - `STATUS_LOCKED` — the vault is locked. A locked vault cannot say which apps it allows, so every
     app hears this alike. From version 4, also this app holds no lease while the vault is open for
     another (below);
   - `STATUS_NOT_AUTHORIZED` — the user has not allowed this app in, or allowed a different install or
     version of it;
   - `STATUS_OK`, with an `IEncriSession` and the `Grant` it carries.
2. **The session is this app's alone.** encri checks on every call that the caller is the app the
   session was opened for. It ends when the app calls `end()`, the app's process dies, the user turns
   the app out or allows it again (below), the folder its grant is rooted at is deleted, or the user
   turns access for other apps off. **It survives a lock**: while the vault is
   locked every call answers `STATUS_LOCKED`, and the listener hears the lock and the unlock.

### Leases (version 4)

**Each app unlocks the vault for itself** (L29). An unlock gives the app that asked for it a lease, and a
session answers as locked unless its app holds one, whether or not another app does.

- **A lease lasts the length the user chose on encri's screen**: 15 minutes unless the app asks for another,
  up to 12 hours. **Every call the app makes starts that length again**, on any of its sessions, and so does
  `renew()`. With none, the lease ends and the app's calls answer `STATUS_LOCKED`.
- **No lease lasts past 12 hours after the unlock that issued it**, however often it is renewed.
- **The listener hears the app's own lease**: `STATE_UNLOCKED` when it starts, `STATE_LOCKED` when it ends
  or the vault locks.
- **When a lease ends**, the app's handoffs end and a write it has in flight is abandoned. A descriptor it
  has open goes on serving, as across a lock. The session itself goes on.
- **The vault locks when the last lease ends**, for every app, as it does when the user locks it on
  encri's own screens.
- An encri below version 4 has one unlock for every app, and `lock()` locks it for all of them. A client
  can tell the two apart only by the version.

### Asking the user

- **Allowing an app in:** start an Intent with action `com.systemhalted.encri.api.action.AUTHORIZE`,
  the package set to encri's, and `com.systemhalted.encri.api.extra.RIGHTS` holding the rights asked
  for, **with `startActivityForResult`**. encri names the app from the system's record of who started
  the screen, which only `startActivityForResult` sets; started any other way, the screen refuses. The
  user chooses whether to allow the whole vault or one folder. `RESULT_OK` carries the rights allowed in
  the same extra.
- **What the user allows replaces the app's grant**, with exactly the rights asked for: ask for every
  right the app means to keep, the ones it holds included, because asking for fewer narrows the grant.
  Allowing ends every session the app holds, each of which hears `STATE_ENDED`; open a new one. Refused
  or backed out of, the screen answers `RESULT_CANCELED` and nothing changes: the grant and its
  sessions go on.
- **Unlocking:** start action `com.systemhalted.encri.action.UNLOCK` **with `startActivityForResult`**, the
  package set to encri's. From version 4 it unlocks for the app that started it, named from the system as
  the consent screen names it, and for no other: it answers `RESULT_OK` once that app holds a lease, at once
  if it already holds one, and after the user authenticates on encri's screen if it does not, **even while
  the vault is open for another app**. Put the length to offer in
  `com.systemhalted.encri.api.extra.LEASE_MINUTES`, from 1 to 720; the user may choose another, and
  `RESULT_OK` carries the length chosen in the same extra. Backed out of, it answers `RESULT_CANCELED`.
  Below version 4 it answers `RESULT_OK` once the vault is unlocked, at once if it already is.

### Backups are encri's own screens

A backup file and a restore from one are not requests a session makes. Their passphrases open the whole
vault, so they are only ever typed on encri's own screen. A client offers an entry that opens that screen:

| Action | The screen |
|---|---|
| `com.systemhalted.encri.api.action.SAVE_BACKUP_FILE` | save a backup file of the whole vault where the user picks |
| `com.systemhalted.encri.api.action.RESTORE` | restore a backup file into the vault, beside what is there |

Start each with `startActivity` and the package set to encri's. No session or grant is needed. encri
reads nothing from the Intent and answers no result: where a file goes or comes from is picked in the
system picker, and what happened is encri's to say. An encri that predates these actions does not answer
them, so resolve the Intent before offering the entry.

### Rights

| Bit | Name | Allows |
|---|---|---|
| 1 | `RIGHT_READ` | listing, looking up, reading, previews and handoffs. Every grant carries it |
| 2 | `RIGHT_WRITE` | replacing a document's content, renaming it, setting its times |
| 4 | `RIGHT_CREATE` | creating documents and folders |
| 8 | `RIGHT_DELETE` | deleting documents and folders, a folder with everything in it |
| 16 | `RIGHT_MOVE` | moving documents and folders |

A grant is rooted at the whole vault or at one folder. **An id outside it answers `STATUS_NOT_FOUND`**,
the same as an id that does not exist. The folder a grant is rooted at cannot be renamed, moved or
deleted through it, and its parent reads as null. **If another app deletes that folder, the grant is
gone**: its sessions end, and the app is let in again only by asking.

## What a session can do

- **`stat(id)`** — one document or folder. Every entry carries its name, MIME type (folders are
  `vnd.android.document/directory`), created and modified times, a document's size, and a folder's
  count of direct children.
- **`list(folderId, after, limit)`** — a page of a folder's children in name order. Pass `next` back as
  `after` for the following page; encri caps the page size.
- **`measure(folderId)`** — everything under a folder, counted: bytes, documents and folders.
- **`openRead(id)`** — a read-only descriptor that seeks and may be mapped or handed to another app. It
  fails at its next read when the session ends or access for other apps is turned off. It goes on serving
  across a lock, as an open file does: the lock stops new requests, not a document already open.
- **`openWrite(id, listener)`** — the write end of a reliable pipe. Write the new content and close it
  cleanly to save it; close it with an error, or let your process die, and nothing is saved. The
  listener says whether it was saved, and if not, why. A write through a pipe cannot seek.
- **`create`, `rename`, `move`** take `FLAG_FREE_NAME` to pick the first free name rather than answer
  `STATUS_NAME_TAKEN`. **`delete`** deletes a folder with everything in it.
- **`setTimes(id, created, modified)`** — -1 leaves a time as it is.
- **`requestThumbnail(id, width, height, listener)`** — a ticket now, and later an encoded PNG or JPEG
  on a descriptor, no larger than the size asked on either side, its aspect kept, and never larger than the
  picture itself. `cancelThumbnail(requestId)` if it is no longer wanted.
- **`handOff(ids)`** — a `content://` URI per document, granted to your app for reading, to pass to
  another app with `FLAG_GRANT_READ_URI_PERMISSION`: *open with*, or the share sheet. It reveals neither
  the document's id nor its name. From version 2, the app it reaches reads a name made from the URI through
  `OpenableColumns`, twelve hex digits and an extension from the document's type, such as `3f9c2a71e0b4.jpg`;
  an encri at version 1 gives it the document's own (L24). Every handoff ends when the vault locks, the app's
  lease ends (version 4), the session ends or `revokeHandoffs` is called.
- **`handOffNamed(ids)`** (version 2) — the same, except that the app it reaches reads the document's own
  name. Ask for it only when the user has ticked, for this handoff, to send the name, in the dialog you show
  before a share or an *open with* (L25).
- **`space()`** — how much more the vault can hold, after encri's framing.
- **`lock()`** — from version 4, ends this app's lease and no other's; locking the vault for every app is
  the user's, on encri's own screens. Below version 4 it locks the vault for every app and for encri.
- **`renew()`** (version 4) — keeps this app's lease alive without touching a document, and answers how long
  it has left in milliseconds, `remainingMillis`. `STATUS_LOCKED` once the lease has ended: it is not renewed
  back into being.

## Listeners

All three are `oneway`: encri never waits for a client to answer.

- `IVaultListener.onStateChanged(state)` — `STATE_LOCKED`, `STATE_UNLOCKED`, or `STATE_ENDED` when the
  session is over. From version 4 the first two are this app's lease. Ignore a state you do not know.
- `IVaultListener.onFolderChanged(folderId)` — best effort, as SAF's notifications are.
- `IWriteListener.onWriteFinished(result)` and `IThumbnailListener.onThumbnail(requestId, result)`.

## The backup app (version 3)

One app backs a vault up: the one the user set backups up with (L27). It holds the backup folder's grant and
no key, and serves the folder to encri, which runs each backup into it. A companion has no use for any of
this; nothing here reads a document.

### Setting up

Start `com.systemhalted.encri.api.action.SET_UP_BACKUP` with `startActivityForResult` and encri's package,
carrying the folder as `EXTRA_BACKUP_FOLDER`, an `IBackupFolder`'s binder put in the extras' `Bundle`, and the
folder's provider authority as `EXTRA_BACKUP_FOLDER_AUTHORITY`. Check that encri is trusted first: the Intent
hands it the folder. encri asks for the unlock and the passphrase on its own screen, names the app from the
system, and refuses a folder in its own provider. It answers `RESULT_OK` with `EXTRA_BACKUP_SET_UP`,
`BACKUP_CREATED` or `BACKUP_RECONNECTED`, or `RESULT_CANCELED` having set nothing up. Setting up replaces any
backup the vault had, and the app it had it with.

### The session

`openBackup(listener)` answers, in this order, `STATUS_ACCESS_OFF`, `STATUS_INVALID` for no listener,
`STATUS_NOT_AUTHORIZED` for any app but the one backups were set up with, or `STATUS_OK` with an
`IEncriBackup`. **It opens while the vault is locked.** Never call it below version 3.

- **`state()`** — whether a backup is set up, whether the vault is locked, and whether a stopped run waits.
- **`run(folder, keep)`** — backs up into `folder` now, keeping `keep` generations, 1 to 1,000. Unlocked, a
  whole run; locked, the rest of a run that stopped part way, or `STATUS_LOCKED` when none waits. It answers
  `STATUS_OK` as the run starts, `STATUS_BUSY` while another goes, and the run's end comes once on the
  listener's `onRunFinished`, with `onRunProgress` at least every 30 seconds until then.
- **`stop()`** — the run that is going stops between copies, keeping what it copied for the next.
- **`stopBackups()`** — encri forgets the backup and the app. Nothing in the folder is touched.
- **`end()`**, which stops the session's run.

A run's end is `STATUS_OK` with one of the `RUN_` outcomes, or a status saying why it came to none. It names
no document.

### The folder

`IBackupFolder` is the app's, and encri calls it during a run and while its set-up screen is open, one call at
a time, with a minute to answer each. Only the backup's own files are named: names beginning `encri-` in
`[0-9A-Za-z._-]`, at most 128 characters. Answer every other name `STATUS_INVALID`, and list no other file.

- **`list(after, limit)`** — the backup's files in name order, at most `limit` (1 to 1,000) after `after`. The
  first page, `after` null, lists the folder, and the rest come from that listing. Never answer a listing the
  provider says is still loading: ask again, then answer `STATUS_FAILED`.
- **`openRead(name)`** and **`openWrite(name)`** — the provider's own descriptor. A write starts the file
  afresh, creating it if need be; a new file the provider names otherwise is `STATUS_NAME_TAKEN`.
- **`delete(name)`** — `STATUS_NOT_FOUND` if it was not there.

### The unlock

While a backup is set up, encri sends `com.systemhalted.encri.api.action.VAULT_UNLOCKED` to the backup app's
package at each unlock: from version 4, when the vault's key comes into memory, which is the first lease after
none, and not at every app's lease. It carries nothing, and anyone can send it, so it is only ever a reason to ask encri.
