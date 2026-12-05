# L31 — A grant is the whole vault, or any set of folders and documents, for an app that says it can hold one

*2026-12-01 · accepted on the user's direction, and **flagged for veto on three points** (below). encri's half is its
D153. **Amends L11**, whose grant is the whole vault or one folder, and **L23**, whose deleted folder ends the grant.
It comes in a contract version after L29's. **Nothing is built.***

#### What was asked

encri D152's automation app is limited by default to a folder of its own, and the user can add more. The user settled
it: *the grant should apply to multiple folders, a single file, or the whole vault root.* The contract had only the
whole vault or one folder (L11), and encri D114 had named a document as a scope that D120 did not build.

#### The wire

- **A grant is the whole vault, or a set of roots, each a folder or a document.** One folder, several folders, one
  file, or folders and files together are all the same shape: a set. An id inside none of them answers
  `STATUS_NOT_FOUND`, as one outside a grant does now (L11).
- **An app says it can hold such a grant** with `EXTRA_SEVERAL_ROOTS`, `true`, on `ACTION_AUTHORIZE`. Without it,
  encri's screen offers the whole vault or one folder, exactly as it does today. A client built before this record
  expects one folder at its top, and would call `list` on a document; the extra keeps it from ever being handed one.
- **`Grant` appends `Entry[] roots`**: every root, the vault's own for the whole vault. `scope` keeps its meaning for a
  grant of one folder or the whole vault, and is null when a grant has several roots or a document root. Only an app
  that sent the extra can see either, and it reads `roots`.
- **Each root behaves as one does today.** Its parent reads as null, and it cannot be renamed, moved or deleted
  through the grant. A document root can be read, and written or appended to if the rights allow, which makes a grant
  of one log file with `RIGHT_APPEND` (L30) the narrowest grant a logging app can hold.
- **A root another app deletes leaves the grant**, and the app's sessions end, as L23 has them end today. The grant is
  gone when its last root is.

#### Flagged for veto

1. **One shape for every case**: several files are allowed as well as one, because a set with one rule is simpler
   than a set with an exception.
2. **The app opts in.** A client that does not send the extra is offered only what it can show.
3. **`scope` is null for a grant only `roots` can describe**, rather than holding the first root, which would show an
   app part of its grant as if it were all of it.

#### Rejected

- **Offering several roots to every app.** A client built for one folder would show one root, or fail on a document.
- **A grant per root**, several grants per app. What the user allows replaces an app's grant whole (L23), and rights
  differing per root are nothing the user asked for.

#### Not verified

Nothing is built. Owed here: the extra and the field, with `ParcelableEvolutionTest` reading a grant both ways, the
client, `PROTOCOL.md`, and `AgainstEncriTest` reaching a document root and refused outside it.
