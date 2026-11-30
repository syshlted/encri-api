# Signing fingerprints

The keys SystemHalted's encri apps are signed with, so that a build can be checked against them (encri D115, L22).
Every release of this repository is inside a tag signed with GPG key `E483D747728C1C9EA213FB29615692825276E947`,
which is published on keys.openpgp.org and on GitHub, so this file cannot be changed without the tag showing it.
The same fingerprints are in Encri Files' repository, on each app's Play listing and on the website; they should
all agree.

## The app signing certificate

encri and Encri Files are signed with one key, the same on Google Play and on GitHub, so an app can move between
them without being uninstalled.

| App | Package | SHA-256 of the signing certificate |
|---|---|---|
| encri | `com.systemhalted.encri` | `BA:30:D5:EE:37:95:21:AA:A4:C4:C7:38:12:8A:DA:6A:29:4F:AC:41:1F:A4:79:AF:B0:7D:78:B5:EE:4C:CC:49` |
| Encri Files | `com.systemhalted.encri.files` | `BA:30:D5:EE:37:95:21:AA:A4:C4:C7:38:12:8A:DA:6A:29:4F:AC:41:1F:A4:79:AF:B0:7D:78:B5:EE:4C:CC:49` |

Check an installed app with [AppVerifier](https://github.com/soupslurpr/AppVerifier), which accepts these lines:

```
com.systemhalted.encri
BA:30:D5:EE:37:95:21:AA:A4:C4:C7:38:12:8A:DA:6A:29:4F:AC:41:1F:A4:79:AF:B0:7D:78:B5:EE:4C:CC:49

com.systemhalted.encri.files
BA:30:D5:EE:37:95:21:AA:A4:C4:C7:38:12:8A:DA:6A:29:4F:AC:41:1F:A4:79:AF:B0:7D:78:B5:EE:4C:CC:49
```

or a downloaded APK with `apksigner verify --print-certs <file>.apk`.

encriox, the browser, is signed with a key of its own, not encri's: it runs the web's code all day, and is signed
every two weeks (encriox W17, L28).

| App | Package | SHA-256 of the signing certificate |
|---|---|---|
| encriox | `com.systemhalted.encriox` | `EB:4C:BE:30:F0:09:81:CD:EA:49:89:A9:97:90:D0:B6:B0:30:25:38:52:78:78:90:71:74:65:64:D1:FE:E1:4F` |

```
com.systemhalted.encriox
EB:4C:BE:30:F0:09:81:CD:EA:49:89:A9:97:90:D0:B6:B0:30:25:38:52:78:78:90:71:74:65:64:D1:FE:E1:4F
```

## The code transparency key

Google Play re-signs what it serves, so its builds also carry a code transparency file, signed with a key only
SystemHalted holds and used for nothing else. It shows that the code Play serves is the code that was uploaded
(encri D115, D140).

| Apps | SHA-256 of the code transparency key certificate |
|---|---|
| encri, Encri Files | `D2:2C:14:60:E5:51:7A:2C:51:7B:BD:83:DF:00:A5:CA:4C:4D:C1:49:4A:93:17:63:3A:62:01:64:5F:27:72:65` |
| encriox | `53:8C:EB:49:60:E7:BE:F1:ED:94:4A:51:47:A1:30:F2:28:A3:71:F9:F4:34:2E:73:20:AC:71:0D:A1:96:DA:1B` |

Check an app installed from Play with
`bundletool check-transparency --mode=connected_device --package-name=<package>`, and compare the fingerprint
it prints with this one.
