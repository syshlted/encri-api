# L33 — Every Intent for one of encri's screens is given only for an encri the app trusts

*2026-12-03 · accepted: the user asked for the fix on 2026-12-03, after encri's security review of 2026-12-02 found
the gap; **flagged for veto on its shape** (below). **Amends L12**, whose trust check guarded the bind alone, and
**L20**, whose screens' Intents were given whatever was installed. The contract and its version do not change.
Committed as L30 in `3fb20b2` and renumbered the same day, because the leases' designs on `leases-and-append` hold L29
to L32.*

#### The gap

`connect` and `setUpBackupIntent` check that the encri installed is signed by a key the app trusts before they hand
it anything (L12, L27). The four other screens did not: `authorizationIntent`, `unlockIntent`, `saveBackupFileIntent`
and `restoreIntent` named encri's package and nothing more. A package name is not an identity. Once encri is
uninstalled, any app can be installed as `com.systemhalted.encri`, and an app that offers one of these screens without
connecting first sends the user to it: one restored from saved state, or Encri Backup's two entries, which need no
connection (L20). Two of the screens are where the user types the vault's passphrase or a backup file's.

#### The standard, and the decision

An Intent that carries something, or leads the user to type something, that only one app may see goes to that app
alone, and only once its signing certificate is checked: an explicit package is not enough, because the package can
change hands. That is Android's own guidance for explicit Intents and `PackageManager.hasSigningCertificate`, and
OWASP MASVS-PLATFORM-1's for the target of an app's IPC. `PackageIdentity` already makes the check at every API level,
as `hasSigningCertificate` does from API 28 (L12).

**Each of the four takes the app's `Context` and an `EncriTrust`, as `setUpBackupIntent` does, and answers null unless
`Encri.availability` is `Ready`.** One private `ifTrusted` builds all five Intents, so a sixth screen gets the check
by being built the same way. It costs one `getPackageInfo`, which `setUpBackupIntent` already makes on the main
thread.

*Rejected:* gating only the two screens that ask for a passphrase. Authorization's screen names the app and grants
it the vault; a lookalike that answered it could tell the app it was allowed.
*Rejected:* new functions beside the old ones, the old deprecated. Nothing is released, every app builds encri-api
from source at a pin (encri D126), and an old signature left callable is the bug left callable.
*Rejected:* taking the Intents from an `EncriConnection`, which was checked at connect. Backup files' screens need no
connection (L20), and an app restored from saved state often has none.
*Rejected:* checking again when a result arrives. A result tells an app nothing it acts on without a session, and a
session needs the bind, which is checked.

**Flagged for veto:** the shape. Four public signatures change, and every app's call sites change with them, in the
commit that moves its pin.

**Verified.** A client test asks for all four with no encri installed, then with one signed by a key the app does not
trust, and gets null each time; it failed when `ifTrusted` built the Intent regardless. The tests that pin each
Intent's action, package and extras now install a trusted encri first. The client's API dump changed by exactly the
four signatures.
