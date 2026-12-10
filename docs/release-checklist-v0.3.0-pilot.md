# Release checklist — v0.3.0-pilot

**Do not publish without owner approval.** Follow `docs/publication.md`. This checklist prepares the
unsigned pilot; it does not upload anything.

## 1. Source

```bash
git checkout main
git pull
git status --short          # must be empty
git rev-parse HEAD          # record the release commit
```

- [ ] No credentials, private keys, personal data or local absolute paths in the diff or history.
- [ ] `docs/desktop-support-matrix.md` matches the shipped behaviour.
- [ ] `docs/release-notes-v0.3.0-pilot.md` lists only tested features with their statuses.

## 2. Checks

```bash
./gradlew :valueCore:check
./gradlew :desktopApp:desktopTest      # 84 tests; Nip44Test is a known CRLF failure
./gradlew :desktopApp:check            # fails only on the same Nip44Test
python -m unittest scripts/test_audit_runtime_licenses.py
```

The `Nip44Test` failure is pre-existing on a Windows CRLF checkout: the on-disk SHA-256 differs from
the Git blob, and `git diff main -- desktopApp` is empty. Do not "fix" it by rewriting the file;
confirm the blob instead:

```bash
git cat-file blob HEAD:desktopApp/src/desktopTest/resources/nip44-vectors.json | sha256sum
```

- [ ] All other tests pass.
- [ ] `./gradlew :desktopApp:packageDistributionForCurrentOS` succeeds.
- [ ] `python scripts/audit_runtime_licenses.py` reports every runtime JAR with a known licence and
      no unknown entries.
- [ ] `powershell -File scripts/verify-installation.ps1` returns Installed/RuntimeLicences/ReadMe/
      Launched/Uninstalled all true.

## 3. Package and checksum (local only)

```powershell
$src = "desktopApp\build\compose\binaries\main\exe\QUANTBIT-0.3.0.exe"
New-Item -ItemType Directory -Force dist | Out-Null
Copy-Item $src "dist\QUANTBIT-Windows-0.3.0-Pilot-Setup.exe"
Get-FileHash "dist\QUANTBIT-Windows-0.3.0-Pilot-Setup.exe" -Algorithm SHA256 |
  ForEach-Object { "$($_.Hash.ToLower())  QUANTBIT-Windows-0.3.0-Pilot-Setup.exe" } |
  Out-File -Encoding ascii "dist\SHA256SUMS.txt"
Get-AuthenticodeSignature "dist\QUANTBIT-Windows-0.3.0-Pilot-Setup.exe"
```

- [ ] Installer name, size and SHA-256 recorded in the release notes/validation.
- [ ] Authenticode reports `NotSigned`; do not claim otherwise.
- [ ] `dist/` is git-ignored and is not committed.

## 4. Publish (owner only — not run)

```bash
git tag -a v0.3.0-pilot -m "QUANTBIT desktop 0.3.0 pilot"
git push origin v0.3.0-pilot
gh release create v0.3.0-pilot \
  dist/QUANTBIT-Windows-0.3.0-Pilot-Setup.exe \
  dist/SHA256SUMS.txt \
  --title "QUANTBIT Desktop 0.3.0 Pilot" \
  --notes-file docs/release-notes-v0.3.0-pilot.md \
  --prerelease
```

Gate: audit hand-off and the owner's explicit approval. Do not publish before the testnet factory
address exists; the release notes must not imply a working public Vault.

## 5. After publication

- [ ] Release and both assets return HTTP 200 without authentication.
- [ ] Downloaded installer matches `SHA256SUMS.txt` and the local artifact.
- [ ] The installed app launches, shows the Vault channel, and reports the Vault as unconfigured
      without a factory (honest empty state).
- [ ] README download links point at the new tag; the old tag stays available.
- [ ] No source, log, credential or personal content is attached.

## Rollback

Delete the release and tag, restore the README link to `v0.2.0-pilot`, and keep the local artifacts.
The application is a per-user install; users uninstall through Settings → Apps.
