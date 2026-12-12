. (Join-Path $PSScriptRoot 'project-env.ps1')
& powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File (Join-Path $WorkHoursWorkspace 'scripts\gradle.ps1') -ProjectPath $WorkHoursBuildPath assembleDebug lintDebug testDebugUnitTest
if ($LASTEXITCODE -ne 0) { throw 'Build or checks failed.' }
$WorkHoursArtifacts = Join-Path $WorkHoursWorkspace 'build\work-hours'
New-Item -ItemType Directory -Path $WorkHoursArtifacts -Force | Out-Null
$WorkHoursApk = Join-Path $WorkHoursArtifacts 'work-hours-1.2.1-debug.apk'
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk') -Destination $WorkHoursApk
& (Join-Path $WorkHoursWorkspace 'scripts\verify-apk.ps1') -ApkPath $WorkHoursApk
$WorkHoursHash = (Get-FileHash -LiteralPath $WorkHoursApk -Algorithm SHA256).Hash.ToLowerInvariant()
[System.IO.File]::WriteAllText("$WorkHoursApk.sha256", "$WorkHoursHash  work-hours-1.2.1-debug.apk`n", [System.Text.Encoding]::ASCII)
Write-Output "APK: $WorkHoursApk"
