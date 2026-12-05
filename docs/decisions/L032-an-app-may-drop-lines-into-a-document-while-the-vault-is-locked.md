# L32 — An app may drop lines into a document while the vault is locked, and encri files them at the next unlock

*2026-12-01 · accepted on the user's direction, and **flagged for veto on four points** (below). encri's half is its
D154. It comes in a contract version after L30's, whose append it files through. **Nothing is built.***

#### What was asked

Under the interactive requirement, a log line from a background macro is refused while its app holds no lease (L29,
L30). encri D152 proposed a box an app can only write into, and the user chose it: *I like a write only drop box for
log lines. Let's add this.*

#### The one idea

**The app hands encri a line at any time, locked or not, and encri seals it at once to a key only an unlock opens.**
encri files the line into its document the next time the vault's key is in memory. The app holds no key, reads
nothing, and needs no lease to drop. It needs one only to set a drop box up.

#### The wire

- **`RIGHT_DROP = 64`** allows an app to set up drop boxes on documents within its grant. The registry gains the word
  `drop` (L15).
- **`DropBoxResult openDropBox(String documentId)`, appended to `IEncriSession`**, needs a lease, like every session
  call (L29). It answers a drop id, an opaque string, for this app and this document; asked again for the same
  document, it answers the same id. **`Outcome closeDropBox(String dropId)`** ends one. Lines already dropped are
  still filed.
- **`Outcome drop(String dropId, in byte[] bytes)`, appended to `IEncriService`**, needs no session and works while
  the vault is locked. encri knows the caller from a record kept outside the vault's seal, as `openBackup` does (L27).
  It answers, in this order: `STATUS_ACCESS_OFF` when access for other apps is off; `STATUS_NOT_AUTHORIZED` for a drop
  id that is not this app's, or does not exist, alike; `STATUS_INVALID` for no bytes or more than 64 KiB;
  `STATUS_NO_SPACE` when this app already has 4 MiB waiting, or the phone is full; else `STATUS_OK`, once the line is
  sealed and on encri's storage.
- **encri files the lines in the order it took them**, each document's waiting lines as one append (L30, encri D154).
  It adds nothing to them: no time, no separator. A line carries its own newline and its own time.
- **A line is never filed twice, and a line encri answered `STATUS_OK` is never lost** short of the phone's storage
  being wiped. A line whose document has left the grant, or been deleted, by the time it is filed is discarded, and
  encri counts it on its own screen (encri D154).
- **Turning an app out ends its drop boxes.** Lines it dropped while it was let in are still filed.

#### Flagged for veto

1. **Dropping needs no lease**, and setting a box up does. A drop box is the one thing an app may do with no lease.
2. **encri adds nothing to a line.** The app writes its own time and its own newline.
3. **64 KiB a line, and 4 MiB waiting per app.** The second is what stops an app filling the phone while the vault is
   locked.
4. **A line whose document is gone is discarded**, and only counted.

#### Rejected

- **The app sealing its own lines** to a public key it was given. Every client would carry the cryptography, the app
  would have to be running at the next unlock to hand them over, and it could not learn when they were filed.
- **A lease that never ends for dropping**, which is L29's lease with the read taken out by a promise rather than by
  the key.
- **A time or separator added by encri.** The line's format is the app's; a log's is not encri's to choose.

#### Not verified

Nothing is built. Owed here: the right, both methods, `DropBoxResult` and the version, with `WireNamesTest` and the
append-only check; the client; `PROTOCOL.md`; and `AgainstEncriTest` dropping lines with the vault locked, then
reading them filed, in order and once, after an unlock.
