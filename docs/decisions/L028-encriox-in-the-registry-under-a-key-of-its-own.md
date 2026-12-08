# L28 — encriox in the registry, under a key of its own

*2026-11-27 · proposed for review on a branch, `registry-encriox`, and **flagged for veto on three points**
(below), **all three confirmed 2026-12-08** ("The 3 flags are ok."), and merged to `master` that day. Fills what
encriox's W17 asked of this repository: its entry, filed as soon as its key exists, with a floor (W8, encri D130). The
registry is this repository's to review (L15); encri recognizes the entry only once its pin names a commit that has
it.*

**The key exists.** encriox's own app signing key, `encriox-app-signing`, was made on 2026-11-20 by the suite's key
tool, with a code transparency key of its own; its certificate is in the superproject's `keys/certs/`, SHA-256
`EB:4C:BE:30…E1:4F`. It is not encri's: encriox W17 gives the reasons, chiefly that the browser runs the web's code
all day and is signed every two weeks.

**The entry**, `registry/com.systemhalted.encriox.app`: developer SystemHalted, as L22's; its source at
`https://github.com/syshlted/encriox`, whose `patches/` are its source on a Firefox release tag (encriox W9); that
certificate; and the four rights its source asks for, `read write create delete`, which are `EncriVault.RIGHTS` in
its patch 0014. It reads and, the first time, makes its key in the vault, `.encriox.key`, deleting a copy that does
not read back; and it writes downloads into the vault, deleting one that is not whole. It never moves a document.

**The floor is a version code of 2026-11-27's first hour.** encriox's codes are Fenix's, made from each build's hour
since 2014-12-28 in 17 bits, 64-bit builds' a bit above 32-bit builds' of the same hour (encriox W17's decision 5).
`2016198656` is the 32-bit code of 2026-11-27T00:00Z: every release encriox signs is built after it, and no build
before it was ever signed with its key. The validator says the entry back.

**`FINGERPRINTS.md` names it**, its signing certificate and its transparency key's, apart from encri's, as a key of
its own. **The registry's README** counts two apps.

#### Flagged for veto

**All three confirmed by the user, 2026-12-08.**

1. **The floor is today's first hour**, not the version code of encriox's first signed release, which does not exist
   yet: a later floor can only refuse more. Raising it to that release's code once it is signed is the stricter
   choice.
2. **`delete` is reviewed in**, though encriox deletes only what it made itself and could not finish. Without it, a
   download cut short would stay in the vault, and so would a key that did not read back.
3. **The source named is encriox's repository, not a Firefox checkout**: a reviewer reads the patches and the tag
   `firefox-release` names, and builds with its `scripts/fetch` and `scripts/build`.

#### Not settled here

- **Fenix's version codes run out** at 2^17 hours, on 2029-12-10, and Fenix's own build refuses to make one from
  2028-12-09 (`ConfigPlugin.kt`). Mozilla's Firefox has the same limit and will move first; encriox follows it. A floor
  under a new scheme is a new entry's question.
- **encri's pin.** encri builds in the registry of the encri-api commit its `config/encri-api.pin` names, so encriox
  is recognized from the first encri release whose pin has this entry (encri D130). That bump is encri's.
