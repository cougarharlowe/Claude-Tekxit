# Homebrew Tekxit data (copied from Cougar's PC, 2026-10-21)

- memory-by-mod-top40.csv: shallow live heap per owner after a full GC, staging test boot on an empty server (spark heap summary, 1,068.6 MB total, 29,371 classes). Shallow sizes only; Java arrays/strings belong to whichever mod holds them. Full tables on the PC: Desktop\Tekxit-update\homebrew\analysis\memory-by-mod.csv, heap-classes-top200.csv.
- Full mod inventory (188 jars, name, version, side, coremod, mixins, sha1): on the PC at Desktop\Tekxit-update\homebrew\analysis\mod-inventory.csv. 166 both sides, 22 client-only; 52 coremods, 27 with mixin configs.
- Staging boot loaded 14 dimensions (0, -1, 1, 684-688, 4, -11325, -9999, 2, 7, 17) and "Loaded 1851 advancements" once per dimension.
- Technic backup: Desktop\Tekxit-update\backups\technic-full-20261021-0204\ (43,365 files, 25.38 GB, verified; users.json, oauth\, .ReAuth.cfg excluded; RESTORE.txt inside).
- Plan doc: https://claude.ai/artifact/CYdyzrX1nvcSQ6CDcMsszH
