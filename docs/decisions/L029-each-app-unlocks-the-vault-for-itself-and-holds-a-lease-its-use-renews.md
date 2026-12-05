# L29 — Each app unlocks the vault for itself, and holds a lease its use renews

*2026-12-01 · accepted on the user's direction, and **flagged for veto on five points** (below). The design is the
contract's half; encri's half is its D150. **Amends L11**: a session answers `STATUS_LOCKED` to an app that holds no
lease, and `lock()` ends the caller's lease alone. Contract version 4. ~~**Nothing is built**; the user starts it in the
next session, ahead of the rest of the queue (`ROADMAP.md`).~~ **The wire and the client are built (2026-12-05);
encri's half is its D150; the two were run together across two apps on the G6 the same day.***

#### What was asked

The user asked how hard it would be to *securely require separate apps to unlock the vault, without interrupting
other active apps*: an automation app unlocking the vault would bring up encri's unlock screen even when another app
had unlocked it, and Encri Files opened afterwards would ask again. Each unlock starts a lease, as in DHCP or a TLS
session, that stays alive while the app reads or writes, or sends a heartbeat, before it runs out.

The question came from encri D152, an automation app that keeps the interactive requirement. Today one unlock opens
the vault to every app the user has let in, and any of them can lock it for all the others (L11, flag 2).

#### The one idea

**An unlock is given to one app, and a session answers as locked unless its app holds a lease.** The vault's key is
still one key in encri's process (encri D150). What is per app is encri's refusal, which is the same kind of
protection a grant already is. A key per app would buy nothing: encri decrypts for every app either way.

#### The wire

- **`ACTION_UNLOCK` unlocks for the app that started it.** encri names the app from `getCallingPackage`, so the screen
  must be started with `startActivityForResult`, which `PROTOCOL.md` already asks for. Started any other way, it gives
  no app a lease. It answers `RESULT_OK` once that app holds a lease: at once if it already holds one, and after an
  authentication on encri's screen if it does not, **even when the vault is open for another app**.
- **`openSession` answers `STATUS_LOCKED` to an app that holds no lease**, whether or not another app holds one. That
  is the answer every app hears today when the vault is locked, and a client already meets it by starting
  `ACTION_UNLOCK`. So a client written for version 3 needs no change to work under leases.
- **A session's calls answer `STATUS_LOCKED` when its app's lease has ended**, as they do after a lock today. The
  session itself goes on, as it does across a lock (L11).
- **`IVaultListener.onStateChanged` tells an app about its own lease.** `STATE_UNLOCKED` when the lease starts,
  `STATE_LOCKED` when it ends. No new state.
- **Every call an app makes renews its lease.** A read, a write, a listing: any call on any of its sessions.
- **`LeaseResult renew()`, appended to `IEncriSession`**, renews the lease without touching a document, and answers
  how long it has left in milliseconds. That is the heartbeat the user asked for, and it is optional. It answers
  `STATUS_LOCKED` when the lease has already ended: a lease is not renewed back into being.
- **A lease lasts 15 minutes by default, and each one can be given up to 12 hours**, on the user's word. An app may
  ask for a length with `EXTRA_LEASE_MINUTES` on `ACTION_UNLOCK`, from 1 to 720. encri's screen offers it, or 15
  minutes when none is asked, and the user may choose another (encri D150). `RESULT_OK` carries the minutes chosen in
  the same extra.
- **Each call, and `renew()`, starts the length again from that moment.** No renewal carries a lease past 12 hours
  after the authentication that issued it. `renew()` answers the time left as a duration, not a time of day, so
  neither clock has to be right.
- **`lock()` ends the caller's lease alone.** Locking the vault for every app stays with the user, on encri's own
  screens (encri D150).
- **A handoff ends with the lease of the app that made it**, where today it ends at a lock.
- **The backup app is unaffected.** `openBackup` opens locked as before (L27). `ACTION_VAULT_UNLOCKED` is sent when
  the vault's key comes into memory, which is the first lease after none, and not at every app's lease.

**Version 4** brings `renew()`. A client never calls it below version 4. An encri below 4 has one unlock for every
app, and a client can tell the two apart only by the version.

#### Why it can be done now

The contract freezes at its first `v*` tag (encri D136). After that, methods are only appended (L18), and the new
meanings of `lock()` and of `ACTION_UNLOCK` could come only as new methods and new actions beside the old ones. Before
the tag, they replace them. That is why the user moved this ahead of the release queue.

#### Flagged for veto

1. **`lock()` ends only the caller's lease.** L11 let any app lock the vault for everyone, as a file manager's lock
   button. Under leases that would let one app end every other app's lease, which is the interruption the user
   asked to be rid of. Encri Files' lock button and encriox's notification would then lock only their own app (their
   roadmaps).
2. **`ACTION_UNLOCK` no longer answers at once just because the vault is open.** It answers at once only for the app
   that already holds a lease.
3. **A heartbeat renews a lease without touching a document.** An app that sends one can keep its lease while it
   does nothing, up to 12 hours after its authentication, and no longer.
5. **An app may ask for a length, and the user's choice on encri's screen wins.** Reading the user's *up to 12 hours*
   as a cap on renewal as well, and not only on the length chosen, is this record's.
4. **An app with no lease hears `STATUS_LOCKED`**, not a new status. A new status would be unknown to every client
   built before it, and *locked* already leads a client to the right remedy, which is to ask for an unlock.

#### Rejected

- **A key per app.** Each document's key would be sealed once for every app that may read it, and encri would still
  decrypt for all of them. It buys nothing that encri's refusal does not, and an app holding a key cannot be contained
  (encri D3, D97).
- **A lease per session or per process.** An automation app's process dies between actions, and a session already
  outlives a lock. The lease belongs to the app.
- **A lease's end as a time of day.** A clock that is set again would move it.
- **A new status for an ended lease**, for flag 4's reason.
- **`lock()` keeping its meaning for every app**, for flag 1's reason.

#### Not verified

~~Nothing is built.~~ **Built 2026-12-05:** `renew()`, appended after `handOffNamed`, `LeaseResult` and `VERSION` 4;
`EXTRA_LEASE_MINUTES` with two constants beside it, `LEASE_MINUTES_DEFAULT` (15) and `LEASE_MINUTES_MAX` (720), so
encri and a client read the bounds from one place. `WireNamesTest` pins the method's position, the version, the extra
and both constants. The client's `renew()` answers a `Duration`, and `Failure.UNSUPPORTED` without asking an encri
below version 4, which its test showed by failing with the check removed; `unlockIntent` takes `leaseMinutes`, held
within 1 to 720. `PROTOCOL.md` describes leases, the unlock, `lock()`, `renew()` and handoffs. **Still owed:** the
client has no reader for the minutes `RESULT_OK` carries, since `renew()` tells the time left; and, as first
written, owed in this repository, in order: the method, `LeaseResult` and `VERSION` 4, with `WireNamesTest`
and the append-only check; the client's `renew()` and its handling of a lease that ends; `PROTOCOL.md` rewritten for
the unlock, `lock()` and handoffs; and ~~`AgainstEncriTest` checking that one app's lease neither opens nor ends
another's, once encri has built D150~~ **`LeasesAcrossAppsTest`, beside it, on the G6 (API 28), 2026-12-05, against
encri at encri-core `2fed6d4`: the test APK built again under a second package, refused as locked while the first
app held a lease, then unlocking and locking for itself, after which the first app still opened a session. Breaking
encri's `lock()` or its check at `openSession` fails it.** Whether Encri Files and Encri Images work unchanged, as
the second point of *The wire* expects, is to be run on a phone, not assumed.
