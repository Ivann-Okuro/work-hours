. (Join-Path $PSScriptRoot 'project-env.ps1')
$WorkHoursPreviews = Join-Path $PSScriptRoot 'build\previews'
New-Item -ItemType Directory -Path $WorkHoursPreviews -Force | Out-Null
Push-Location -LiteralPath $WorkHoursBuildPath
try {
    $WorkHoursPreviewArguments = @()
    foreach ($WorkHoursMethod in @('CalendarPreviews', 'HomePreview', 'EmptyHomePreview', 'StatisticsPreview', 'SettingsPreview', 'FolderPreview', 'EditPreview')) {
        $WorkHoursPreviewArguments += @('--fqn', "com.example.ui.PreviewsKt.$WorkHoursMethod")
    }
    & $AndroidCliPath --sdk $env:ANDROID_HOME preview render app --component-tree --output $WorkHoursPreviews @WorkHoursPreviewArguments
    $WorkHoursPreviewExit = $LASTEXITCODE
} finally { Pop-Location }
exit $WorkHoursPreviewExit
