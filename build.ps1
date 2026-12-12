param([switch]$ForRelease)
. (Join-Path $PSScriptRoot 'project-env.ps1')
$WorkHoursVersion = @{}
Get-Content -LiteralPath (Join-Path $PSScriptRoot 'version.properties') | ForEach-Object {
    if ($_ -match '^(versionName|versionCode)=(.+)$') { $WorkHoursVersion[$Matches[1]] = $Matches[2].Trim() }
}
if ($WorkHoursVersion.versionName -notmatch '^\d+\.\d+\.\d+$' -or [int]$WorkHoursVersion.versionCode -lt 1) {
    throw 'Invalid version.properties.'
}
if ($WorkHoursInWorkspace) {
    & powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File (Join-Path $WorkHoursWorkspace 'scripts\gradle.ps1') -ProjectPath $WorkHoursBuildPath assembleDebug lintDebug testDebugUnitTest
} else {
    Push-Location -LiteralPath $WorkHoursBuildPath
    try { & .\gradlew.bat --console=plain assembleDebug lintDebug testDebugUnitTest }
    finally { Pop-Location }
}
if ($LASTEXITCODE -ne 0) { throw 'Build or checks failed.' }
$WorkHoursArtifacts = Join-Path $PSScriptRoot 'build\distributions'
if ($WorkHoursInWorkspace) { $WorkHoursArtifacts = Join-Path $WorkHoursWorkspace 'build\work-hours' }
New-Item -ItemType Directory -Path $WorkHoursArtifacts -Force | Out-Null
$WorkHoursApkName = "work-hours-$($WorkHoursVersion.versionName).apk"
$WorkHoursApk = Join-Path $WorkHoursArtifacts $WorkHoursApkName
$WorkHoursBuiltApk = Join-Path $WorkHoursBuildPath 'app\build\outputs\apk\debug\app-debug.apk'
if (-not $env:ANDROID_HOME) { throw 'Set ANDROID_HOME to the Android SDK directory.' }
$WorkHoursBuildTools = Join-Path $env:ANDROID_HOME 'build-tools\36.1.0'
$WorkHoursCertificate = @(& (Join-Path $WorkHoursBuildTools 'apksigner.bat') verify --verbose --print-certs $WorkHoursBuiltApk)
if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed.' }
$WorkHoursCertificate | Write-Output
$WorkHoursExpectedCertificate = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'signing-certificate.sha256') -Raw).Trim()
if ($ForRelease -and -not ($WorkHoursCertificate -match [regex]::Escape($WorkHoursExpectedCertificate))) {
    throw 'Signing certificate differs from published APKs. Restore the existing private key outside Git; do not publish this APK as an update.'
}
& (Join-Path $WorkHoursBuildTools 'aapt.exe') dump badging $WorkHoursBuiltApk | Select-String -Pattern '^package:|^sdkVersion:|^targetSdkVersion:|^application-label:|^launchable-activity:|^uses-permission:'
if ($LASTEXITCODE -ne 0) { throw 'Cannot read APK manifest.' }
Copy-Item -LiteralPath $WorkHoursBuiltApk -Destination $WorkHoursApk
$WorkHoursHash = (Get-FileHash -LiteralPath $WorkHoursApk -Algorithm SHA256).Hash.ToLowerInvariant()
[System.IO.File]::WriteAllText("$WorkHoursApk.sha256", "$WorkHoursHash  $WorkHoursApkName`n", [System.Text.Encoding]::ASCII)
[System.IO.File]::WriteAllText((Join-Path $WorkHoursArtifacts 'SHA256SUMS.txt'), "$WorkHoursHash  $WorkHoursApkName`n", [System.Text.Encoding]::ASCII)
Write-Output "APK: $WorkHoursApk"
