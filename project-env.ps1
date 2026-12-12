$ErrorActionPreference = 'Stop'
$WorkHoursWorkspace = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\..'))
$WorkHoursSharedEnvironment = Join-Path $WorkHoursWorkspace 'scripts\android-env.ps1'
$WorkHoursInWorkspace = Test-Path -LiteralPath $WorkHoursSharedEnvironment
if ($WorkHoursInWorkspace) {
    . $WorkHoursSharedEnvironment
} else {
    $WorkHoursWorkspace = $PSScriptRoot
    if ($env:WORK_HOURS_ANDROID_USER_HOME) {
        $env:ANDROID_USER_HOME = $env:WORK_HOURS_ANDROID_USER_HOME
    }
    if (-not $env:ANDROID_HOME -and $env:ANDROID_SDK_ROOT) {
        $env:ANDROID_HOME = $env:ANDROID_SDK_ROOT
    }
    if ($env:ANDROID_HOME) {
        $AndroidCliPath = Join-Path $env:ANDROID_HOME 'cmdline-tools\latest\bin\android.exe'
    }
}
# JDK 17/Gradle test workers on Windows cannot load classes from this Cyrillic path.
# A junction points to the same files; it does not create a second checkout.
$WorkHoursBuildPath = $PSScriptRoot
if ($WorkHoursInWorkspace) {
    $WorkHoursBuildPath = Join-Path $WorkHoursWorkspace '.tools\work-hours-1.2'
} elseif ($PSScriptRoot -match '[^\x00-\x7F]') {
    throw 'Clone this repository to an ASCII path, for example D:\Projects\work-hours.'
}
if ($WorkHoursInWorkspace -and -not (Test-Path -LiteralPath $WorkHoursBuildPath)) {
    New-Item -ItemType Junction -Path $WorkHoursBuildPath -Target $PSScriptRoot | Out-Null
} elseif ($WorkHoursInWorkspace) {
    $WorkHoursLink = Get-Item -LiteralPath $WorkHoursBuildPath -Force
    if ($WorkHoursLink.LinkType -ne 'Junction' -or [System.IO.Path]::GetFullPath([string]$WorkHoursLink.Target) -ne $PSScriptRoot) {
        throw "Build path already exists and points elsewhere: $WorkHoursBuildPath"
    }
}
