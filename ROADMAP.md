# encri-api — roadmap

What is next, and in what order. Why is in `docs/decisions/`, and what happened is in `CHANGELOG.md`. When they
disagree, the decision records win.

## Severity

| | Meaning |
|---|---|
| **S1** | Data loss, a confidentiality breach, or a vault that will not open |
| **S2** | A user-visible wrong answer or failure, with no workaround |
| **S3** | Wrong under a narrow race, or an honest limit that needs disclosing |
| **S4** | Waste, cosmetics, or documentation that contradicts the code |

Severity is about the consequence if it happens, not the odds of it happening.

## Now

The scaffold is done (L1–L4). The design every step below implements is encri's: D113 for the
transport, D114 for who may read the vault, D115 for the repositories, D117 and D118 for the handoff.
encri's own half — the service, the consent screen, the grant table — ~~is encri's build-order step 13,
item 3~~ **was built 2026-10-23 as encri D120**.

1. ~~**The spike encri D113 owes**, on the four phones: hand a `SharedMemory` region over Binder
   read-only and confirm the client cannot make its mapping writable, read what `/proc/self/fd` calls
   it, and measure a Binder round trip. It decides whether the client gets a read path that skips
   AppFuse. Where it lives is an open question (`docs/decisions/open-questions.md`).~~ **Done 2026-10-23 (L14)**
   on three phones and two emulators: the client cannot write through the region, and a block costs about a third of what it costs
   through AppFuse once encri's decrypt is counted. **Not built**, flagged: it waits for a client that reads
   content in its own process, and for the S24, whose memfd-backed `SharedMemory`, if it has one, nothing here
   has run.
2. ~~**The contract's first real surface**: opening a session, the authorization request encri's own
   Activity answers, listing in pages, and opening a document as a proxy descriptor (encri D113,
   D114). Each method appended after `contractVersion()`, and each recorded here as it lands.~~ **Done
   2026-10-22 (L11)**, with writes, move, previews, handoffs, times and sizes as well. Three points are flagged
   for veto there.
3. ~~**The client library**~~ **Done 2026-10-23 (L12)**, binding by action rather than by component (L11) and
   reading encri's signing history itself rather than through `hasSigningCertificate`, which no unit test can
   reach. Five points are flagged for veto there.
4. ~~**`PROTOCOL.md` grows with 2 and 3**~~ **Done 2026-10-23**: an author can integrate from it alone.
5. ~~**The registry** (encri D114, D115): its format, a validator CI runs on every pull request, the
   snapshot encri builds in, and the fingerprints file inside a GPG-signed tag.~~ **Built 2026-10-23 (L15)**, and
   encri reads it (encri D122). ~~Empty until an app has a release key. **The fingerprints file is not**: it lists
   first-party keys that do not exist yet, inside a tag that waits for the first release.~~ **Encri Files listed,
   `RELEASE_CERTIFICATES` set and `FINGERPRINTS.md` written, 2026-10-28 (L22)**, once the keys existed; the file is
   released inside the first `v*` tag.
6. ~~**Device tests** for the client against a real encri, which needs encri's APK on the device or
   emulator; then `instrumented.yml`.~~ **Done 2026-10-23 (L13)**: a stand-in suite on three phones and the API 27
   emulator, the suite against encri on the S9 and the A20, and `instrumented.yml` at API 27 and 36. Left: the
   suite against encri on the G6, which has no encri and a secure keyguard, and on the S24; ~~and the workflow's
   first run on GitHub, which waits for a push~~. **The workflow first ran on GitHub 2026-10-27, at `618e392`, and
   its five runs to 2026-11-11 all passed.**
7. ~~**Dependency scanning of what ships** (L7)~~ **Done 2026-10-22 (L10)**, with the build's tooling
   reported as well, against a triage file. The one advisory with a way in was fixed by Kotlin 2.4.21
   (L9).
8. **Re-read `gradle/osv-scanner.toml` by 2027-01-22**, when every entry in it expires and its
   advisory comes back as an alert. Renew an entry only if its reason still holds.
9. **The backup app's surface in the contract** (encri D137, D146; encri-backup K1). Encri Backup,
   `com.systemhalted.encri.backup` in `../encri-backup`, copies a vault's sealed generations and encrypted blobs into
   a folder whose grant it holds, and holds no key: encri prepares, plans a prune and restores. The contract has no way for it to ask
   yet, and L21 took `ACTION_BACKUPS` out until it has. What the contract must carry, and the six questions open on
   it, are in encri-backup's `encri-boundary` brief (`../encri-backup/.claude/rules/encri-boundary.md`) and its
   roadmap's item 1: a backup right that works while the vault is locked, the folder's contents going into encri, and
   blob streams coming out. It is designed here, as a decision record, with encri's half in encri's. Its registry entry
   (L15) waits on its signing key. ~~Undesigned.~~ **Designed 2026-11-23 (L27)**, flagged for veto: the app serves
   its folder to encri as a binder, and encri backs up into it, locked or not. Contract version 3. **Built here
   2026-11-23**: the wire, `EncriBackup` and `BackupFolder`, and the registry's `backup` right. encri's side is next.
10. **A lease per app, first: the next session starts it, on the user's word 2026-12-01** (L29, encri D150). Each app
    unlocks the vault for itself, and its use or a heartbeat keeps its lease. It changes what `lock()` and
    `ACTION_UNLOCK` promise, so it lands before the first `v*` tag freezes them. In order: `renew()`, `LeaseResult` and
    `VERSION` 4, with `WireNamesTest` and the append-only check; the client's `renew()` and an ended lease;
    `PROTOCOL.md` rewritten; then, once encri has built D150, `AgainstEncriTest` showing that one app's lease neither
    opens nor ends another's. **Built here 2026-12-05**: the wire, the client and `PROTOCOL.md`; ~~`AgainstEncriTest`
    is next~~ **`LeasesAcrossAppsTest` passed on the G6 the same day**, against encri's build. Encri
    Files, Encri Images, encriox and Encri Backup each carry their own item.
11. **Append, after the leases** (L30, encri D151): `openAppend`, `RIGHT_APPEND` and the registry's `append`, with the
    same tests, and `AgainstEncriTest` appending from two sessions at once. It is the log encri D152's automation app
    needs.
12. **A grant of several roots** (L31, encri D153): `EXTRA_SEVERAL_ROOTS` and `Grant.roots`, with
    `ParcelableEvolutionTest` reading a grant both ways, the client and `PROTOCOL.md`.
13. **A drop box** (L32, encri D154), after item 11: `RIGHT_DROP`, `openDropBox`, `closeDropBox`, and `drop` on the
    service, with the registry's `drop`; then `AgainstEncriTest` dropping lines with the vault locked and reading them
    filed, in order and once, after an unlock. Items 11 to 13 only add to the contract, so they may follow the first
    release; item 10 may not.

## Before the first release

- **The first release is encri's and Encri Files' too** (encri D136, 2026-10-27), with internal testing on Google
  Play that week; the contract freezes then.
- ~~**`ACTION_BACKUPS` and `Encri.backupsIntent()`** (L20) name encri's backup screen, which encri D137 moves out of
  encri into two backup apps, `com.systemhalted.encri.backups_free` and `…backups_sub`. Removed, or pointed at
  them, before the freeze; `ACTION_SAVE_BACKUP_FILE` and `ACTION_RESTORE` stay encri's.~~ **Removed 2026-10-27
  (L21)**, flagged for veto. A backup app's own surface (asking encri to prepare a generation, read a folder's
  generations and plan a prune) is undesigned (encri D137), and adds an action when it is.
- ~~**The append-only gate** (L2): every interface's methods in the last released tag must be a prefix of
  its methods now, checked in CI. Until a release exists there is nothing to compare against.~~ **Built (L18)**,
  and live from the first `v*` tag.
- ~~**An API dump check** for the Kotlin surface — the binary-compatibility validator, or Kotlin's own
  ABI validation once AGP's built-in Kotlin exposes it.~~ **Built by kotlin-reflect (L16)**; Kotlin's own does not
  see AGP's compilations yet.
- ~~**The Kotlin floor for consumers** (L3): `languageVersion`, `apiVersion`, `coreLibrariesVersion`. Since
  L9 the default is an app on Kotlin 2.3 or newer, receiving stdlib 2.4.21.~~ **Kotlin 2.1, stdlib 2.2.10 (L17).**
- **`AgainstEncriTest` checks both of L23's promises**, a grant replaced and a grant's folder deleted, which need a
  second package to delete it. The second waits for encri to end a session whose grant's folder is deleted, which
  encri 0.1.0 does not: it drops the grant and leaves the session open. That half is encri's to build, and is filed
  in encri's roadmap as **encri B143**.
- ~~**`handOffNamed` and `VERSION` 2** (L24), built in step with encri D147, whose handoffs give a made-up name.~~
  ~~The method, the client's `handOff(documentIds, withNames)`, `WireNamesTest`'s version, `PROTOCOL.md`'s handoff
  line~~ **built 2026-11-11, with the unit tests of `STATUS_UNSUPPORTED` from version 1**; ~~left: `AgainstEncriTest`
  reading a handoff's name both ways, against an encri that has built D147~~. **Done 2026-11-12 (L24)**:
  `AgainstEncriTest` read it both ways, 10 of 10 on the A20 and on Waydroid, against encri at encri-core `e632c7e`.
  Clients ask for it by a tick on a share or an *open with* (L25).
- **Publishing** (L1): Maven Central, with `com.systemhalted` verified by a DNS record on
  `systemhalted.com`; the signing of artifacts; and reproducible AARs checked as encri's release is
  (encri D116).
- ~~**Consumer R8 rules**, if a `Parcelable` or anything reached by name needs them.~~ **None needed (L18)**,
  measured with a minified app against encri on the A20.

## When the repository is pushed

- ~~**GitHub's initial commit**, `c3b4c92`, shares no history with `master` (L6).~~ **Replaced by a force
  push, 2026-10-23.**
- **Branch protection on `master`**, **refusing a force push again**, which was turned off for the first
  push: signed commits, a review, `ci`, `commit-policy`, both `codeql` jobs and the `dependencies` job for
  what ships required, and code scanning merge protection, so a pull request that adds a high or critical
  alert — from CodeQL or from the build-tooling scan — cannot merge (L7, L10).
- **Merge commits or rebases only**, never a squash (`docs/conventions.md`).
- **Actions must be pinned to a full commit SHA**, a repository setting that is off: every workflow
  already pins (encri D7), and the setting makes an unpinned one fail rather than run.
- **The first `codeql` run on `master` is the baseline** a pull request's results are compared with.
  ~~Check that both languages report~~ — **they do, from 2026-10-23's push, with no alert**; `java-kotlin`
  scanned all 9 of the client's main Kotlin files. **Still to check:** that it lists the aidl tool's Java
  (L7). The run log counts only Kotlin, so the answer is on the repository's CodeQL status page.

## Bugs

- **S4: `encri-contract`'s coverage gate fails now and then in CI, at 14.79% against 90%.** That is the figure with
  the aidl filter off. With the verify task no longer cached (`8a0a170`), `cb4d6e6`'s first CI run still failed and
  its rerun passed; eight other runs of the same code passed. Never seen on a workstation in 44 runs, CI's step
  sequence in one daemon and a fresh clone included. A failing run's own `--info` output is what is missing: CI runs
  Gradle quietly. Until then a failed coverage step on this module is rerun once before it is believed.

## Later

- **The shared-memory read path** (L14), measured and not built: when a client reads a document's bytes in its own
  process, and after the S24 has run the spike on memfd-backed `SharedMemory`. Item 1 in *Now* has the measurements.
