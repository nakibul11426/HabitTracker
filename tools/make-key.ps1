# Makes your signing key and keystore.properties, once. Neither file goes to Git.
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File tools\make-key.ps1
param(
    [string]$Project = (Split-Path $PSScriptRoot -Parent),
    [string]$KeyFolder = (Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'HabitBuilder-key')
)

$key = Join-Path $KeyFolder 'habitbuilder.jks'
$settings = Join-Path $Project 'keystore.properties'
if ((Test-Path $key) -or (Test-Path $settings)) {
    Write-Host "A key or keystore.properties is already there. Nothing was changed."
    Write-Host "  $key`n  $settings"
    exit 1
}

$keytool = @(
    "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe",
    "$env:JAVA_HOME\bin\keytool.exe"
) | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $keytool) { Write-Host 'keytool was not found. Install Android Studio first.'; exit 1 }

function Get-Plain([Security.SecureString]$s) { (New-Object Net.NetworkCredential('', $s)).Password }

Write-Host 'Choose a password for your key. You will not see it while typing.'
$password = Get-Plain (Read-Host 'Password (8 or more letters, numbers or signs)' -AsSecureString)
if ($password -notmatch '^[\x21-\x7E]{8,}$') { Write-Host 'Use 8 or more English letters, numbers or signs, without spaces.'; exit 1 }
if ($password -cne (Get-Plain (Read-Host 'The same password again' -AsSecureString))) { Write-Host 'The passwords are different. Please run this again.'; exit 1 }

New-Item -ItemType Directory -Force $KeyFolder | Out-Null
# Everyone who has the app can read this name, so it holds nothing personal.
$env:HB_KEY_PASS = $password
& $keytool -genkeypair -keystore $key -storetype PKCS12 -alias habitbuilder -keyalg RSA -keysize 4096 -validity 10000 `
    -dname 'CN=Habit Builder' -storepass:env HB_KEY_PASS -keypass:env HB_KEY_PASS
$made = $LASTEXITCODE -eq 0
Remove-Item Env:HB_KEY_PASS
if (-not $made -or -not (Test-Path $key)) { Write-Host 'The key could not be made.'; exit 1 }

$escaped = $password.Replace('\', '\\')
[IO.File]::WriteAllLines($settings, @(
    "storeFile=$($key.Replace('\', '/'))", "storePassword=$escaped", 'keyAlias=habitbuilder', "keyPassword=$escaped"
))
Write-Host "`nDone. Your key: $key"
Write-Host 'Copy that file and your password to a safe place. Without them you can never update the app for people who installed it.'
