# Nebula YouTube

Personal Nebula-branded build of SmartTube (MIT licence, see LICENSE).

- Flavor: `stnebula` (package `uk.nebula.youtube`), set up in `smarttubetv/build.gradle`.
  It reuses the F-Droid variant of the library modules, so there is no Firebase and no built-in updater.
- Branding: `smarttubetv/src/stnebula/res` (name, icons, banner, search provider).
- Build: `.github/workflows/nebula.yml` builds on every push to `master` and publishes
  `nebula-youtube.apk` to the `nebula-latest` release:
  https://github.com/ibirchley/nebula-youtube/releases/download/nebula-latest/nebula-youtube.apk
- Signing: repository secrets `SIGNING_KEY`, `KEY_STORE_PASSWORD`, `ALIAS`, `KEY_PASSWORD`.
  Keep the same key forever, or updates won't install over the old app.

## Pulling in SmartTube fixes

```
git remote add upstream https://github.com/yuliskov/SmartTube.git   # once
git fetch upstream
git merge upstream/master
git push
```

Or use GitHub's "Sync fork" button on the repo page. The Nebula changes are kept to new files plus one
flavor block in `smarttubetv/build.gradle`, so merges rarely conflict.
