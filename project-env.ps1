$ErrorActionPreference = 'Stop'
$WorkHoursWorkspace = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\..'))
. (Join-Path $WorkHoursWorkspace 'scripts\android-env.ps1')
# JDK 17/Gradle test workers on Windows cannot load classes from this Cyrillic path.
# A junction points to the same files; it does not create a second checkout.
$WorkHoursBuildPath = Join-Path $WorkHoursWorkspace '.tools\work-hours-1.2'
if (-not (Test-Path -LiteralPath $WorkHoursBuildPath)) {
    New-Item -ItemType Junction -Path $WorkHoursBuildPath -Target $PSScriptRoot | Out-Null
} else {
    $WorkHoursLink = Get-Item -LiteralPath $WorkHoursBuildPath -Force
    if ($WorkHoursLink.LinkType -ne 'Junction' -or [System.IO.Path]::GetFullPath([string]$WorkHoursLink.Target) -ne $PSScriptRoot) {
        throw "Build path already exists and points elsewhere: $WorkHoursBuildPath"
    }
}
