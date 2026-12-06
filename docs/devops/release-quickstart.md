# PIMS — packaged application quick start

This archive contains a platform-specific PIMS application image and a bundled Java 21 runtime. It is a portable distribution, not a system installer. Keep all files in the extracted application image together. You do not need Maven or a separate JDK to launch it.

## Database setup

PIMS still requires a reachable MySQL server (8.4 was used in CI). Install and start MySQL separately. Back up any existing database. An administrator can initialize the schema using the included `schema.sql` (for example `mysql -u root -p < schema.sql` in a POSIX shell). This script creates the `personal_inventory` database if needed; it does not provision an application account. Configure a dedicated MySQL user with only the required SELECT, INSERT, UPDATE and DELETE privileges on `personal_inventory.*` and use its actual credentials. Never use the disposable CI accounts or commit passwords.

Set these environment variables in a terminal before starting the app:

- `PIMS_DB_URL`: `jdbc:mysql://localhost:3306/personal_inventory` (change host/port as needed)
- `PIMS_DB_USER`: your application database account
- `PIMS_DB_PASSWORD`: its password (required by the app; do not put it in shell history)

### Linux and macOS

From the extracted distribution directory, using bash:

```bash
export PIMS_DB_URL='jdbc:mysql://localhost:3306/personal_inventory'
read -rp 'Database user: ' PIMS_DB_USER
read -rsp 'Database password: ' PIMS_DB_PASSWORD; echo
export PIMS_DB_USER PIMS_DB_PASSWORD
# Linux:
./PIMS/bin/PIMS
# macOS (choose the archive matching your CPU):
./PIMS.app/Contents/MacOS/PIMS
```

Linux requires a graphical desktop and the system GTK/graphics libraries (on Ubuntu 24.04, install `libgtk-3-0t64` if missing). macOS app images are not Developer ID signed or notarized; operating system security checks may prevent launch. Do not disable system security globally. Test on a compatible OS and obtain a properly signed/notarized build for broad distribution.

### Windows (PowerShell)

From the extracted distribution directory:

```powershell
$env:PIMS_DB_URL = 'jdbc:mysql://localhost:3306/personal_inventory'
$env:PIMS_DB_USER = Read-Host 'Database user'
$cred = Read-Host 'Database password' -AsSecureString
$env:PIMS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $cred).Password
try { & .\PIMS\PIMS.exe } finally { Remove-Item Env:PIMS_DB_PASSWORD -ErrorAction SilentlyContinue }
```

The Windows image is not code signed; security warnings may appear. Run only a trusted release, after verifying its checksum. For distribution beyond the team, sign the application appropriately.

## Verify archive integrity

Compare the SHA-256 of the downloaded archive to the accompanying `.sha256` file. On Linux use `sha256sum -c filename.sha256`; on macOS use `shasum -a 256 -c filename.sha256`; on Windows use `Get-FileHash .\filename.zip -Algorithm SHA256` and compare to the sidecar. Checksums detect corruption; they do not independently authenticate a malicious release.

## First use

Create an account with a password of at least 12 characters, or use an existing account. Legacy plaintext credentials are upgraded on successful login; accounts that have not migrated must be reset or migrated before use in a real deployment. Back up the database first and do not revert to the old plaintext login after migration.

Use the dashboard to open inventory, lending, maintenance and analytics. Logout closes the module windows and clears the session.
