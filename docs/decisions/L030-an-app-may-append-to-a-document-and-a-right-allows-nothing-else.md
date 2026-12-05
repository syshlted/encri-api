# L30 — An app may append to a document, a right allows appending and nothing more, and there is no lock

*2026-12-01 · accepted on the user's direction, and **flagged for veto on three points** (below). encri's half is its
D151. It comes in the contract version after L29's, or in version 4 beside it if the two are built together.
**Nothing is built.***

#### What was asked

The user asked what adding file append, with file locking, would involve: an easy, crude, central place to log for
anyone who wants one, such as MacroDroid macros that need logging that is secure and encrypted. It belongs to encri
D152's automation app, and any companion may use it.

#### The wire

- **`DescriptorResult openAppend(String documentId, IWriteListener listener)`, appended to `IEncriSession`.** It
  answers the write end of a reliable pipe, as `openWrite` does (L11). The bytes written to it are added to the end of
  the document when the pipe is closed cleanly. A close with an error, or a writer whose process died, adds nothing,
  and the document stays as it was. The listener says which.
- **Appends to one document land whole, one after another, in the order their pipes close.** No append is lost to
  another, and none is interleaved with another. A write that replaces the document takes its place in the same
  order, so an append that closes after it adds to the new content. How encri keeps that order is its D151.
- **`RIGHT_APPEND = 32`** allows `openAppend` and nothing else beyond what every grant carries. An app that asks for
  read, create and append can start a log and add to it. It cannot rewrite, truncate, rename, move or delete one.
  That is what makes the log worth trusting: a macro that has gone wrong can add lines, and cannot take any away.
- **`RIGHT_WRITE` allows `openAppend` too**, since it can already replace a document with anything.
- **The registry gains the word `append`** (L15), so an entry can list it. An entry that lists it lists `read`, as
  every entry with a document right does.
- **An append needs the app's lease** (L29). A line from a macro while its app holds none is refused with
  `STATUS_LOCKED`, and is the app's to keep or drop. Writing while the vault is locked is an open question of encri's
  (encri D152).

#### No lock

The contract gets no lock. A lock held by one app against others needs an end for when its holder dies or never lets
go, which makes it a lease; and an append, which is what the lock was for, needs none, because encri keeps the order
itself. A read, then a write that must not overwrite somebody else's change, is a different thing, a write that
succeeds only if the document is unchanged since a given time. It is not decided (`open-questions.md`).

#### What it costs

**Each append copies the whole document** (encri D151). That is cheap for a log kept small, and slow for one that
grows without end. Keeping a log small is the app's job: it starts a new file by day or by size. A log that changed
is copied whole into the next backup.

#### Flagged for veto

1. **No lock in the contract**, for the reason above.
2. **The append right carries read**, like every grant (L11). An app can read back the log it writes.
3. **`RIGHT_WRITE` includes append.**

#### Rejected

- **A lock call** (above).
- **A flag on `openWrite`** asking it to append. Version 1 is in apps already, and a second way of writing is a second
  method (L24).
- **Many small documents in place of one log**, a document per line. Every document is a container of its own, and
  listing a day's lines would page through thousands of them.

#### Not verified

Nothing is built. Owed here: the method, the right and the registry's word, with `WireNamesTest`, the append-only
check, the client and `PROTOCOL.md`; then `AgainstEncriTest` appending from two sessions at once against an encri that
has built D151.
