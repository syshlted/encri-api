# encri-api — open questions

> Moved out of `AGENTS.md` on 2026-11-11 (L26), unchanged: that file's *Open questions* section.

## Open questions

- **How the artifacts are signed for Maven Central** (L1): the repository's signing key, or one of
  their own.
- ~~**The Kotlin floor for consumers** (L3).~~ **Kotlin 2.1 (L17).**
- ~~**Where encri D113's spike lives** — a read-only `SharedMemory` handoff and a Binder round trip on
  the four phones. It needs a service and a client in two processes, and either repository could hold
  it.~~ **Here, beside the device tests (L14).**
- ~~**A grant of several folders, or of one document** (L11 roots a grant at the vault or at one folder). encri D152's
  automation app asks for it: its own folder by default, and others the user adds. Until it is answered, the user
  chooses one folder or the whole vault.~~ **Answered by the user 2026-12-01 (L31)**: the whole vault, or any set of
  folders and documents, for an app that says it can hold one.
- **A write that succeeds only if the document is unchanged since a given time**, for an app that reads, edits and
  writes back while another may write too. L30 left it out, and gave the contract no lock in its place.
