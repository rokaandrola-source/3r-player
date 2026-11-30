# 3R Player - release repo

Source of truth for the official 3R Player build.

- Push this tree to `rokaandrola-source/3r-player`.
- Settings > Pages: serve from `docs/` so `update.json` and `supporters.json`
  are reachable at `https://rokaandrola-source.github.io/3r-player/`.
- Repo secrets (from Mohamed's own keystore, kept in the vault):
  `R3_KEYSTORE_B64`, `R3_STORE_PASS`, `R3_KEY_ALIAS`, `R3_KEY_PASS`.
- Release: bump `versionCode`/`versionName` in `app/build.gradle.kts`,
  then `git tag v<versionName> && git push --tags`. CI signs the APK,
  publishes the GitHub Release and refreshes `docs/update.json`.
- Top Supporters: edit `docs/supporters.json` by hand, admin-approved
  entries only (name + amount, or the anonymous "kind stranger" name).
