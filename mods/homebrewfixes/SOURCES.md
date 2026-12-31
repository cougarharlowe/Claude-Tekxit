# Homebrew Fixes source in this repository

Copied from the host PC on 30 December 2026.

| Folder | Version | Where it runs | Notes |
|---|---|---|---|
| `src/` (this folder) | 0.5.8 | staging server and test client | Main development tree: F1 to F19 plus the steel tier, reactor surge and quest dependency fixes. |
| `live-0.5.2-covers/` | 0.5.2-covers | live server and the players' Technic pack | Backport built on 0.5.2: conduit steps (F16), the Extra Utilities 2 portal return fix (F17, only in this tree so far), thermal cover seam and light (F18, F19). |

F20 (cell covers) is still work in progress on the PC and is not included. `F20-cell-covers-WIP.md` describes it.

Both trees build with `build.sh`. It uses no Gradle: it compiles against SRG class dumps from a staging boot plus the staging server's mod jars, so it only works on the host PC. Those jars and dumps are not in the repository.
