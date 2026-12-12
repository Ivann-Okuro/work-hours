$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$WorkHoursRoot = Split-Path -Parent $PSScriptRoot
$WorkHoursResources = Join-Path $WorkHoursRoot 'app/src/main/res'
$WorkHoursSource = [Drawing.Image]::FromFile((Join-Path $WorkHoursRoot 'docs/assets/app-icon-source.png'))
try {
    $WorkHoursTargets = @(
        @{ directory = 'mipmap-mdpi'; size = 48 },
        @{ directory = 'mipmap-hdpi'; size = 72 },
        @{ directory = 'mipmap-xhdpi'; size = 96 },
        @{ directory = 'mipmap-xxhdpi'; size = 144 },
        @{ directory = 'mipmap-xxxhdpi'; size = 192 },
        @{ directory = 'drawable-nodpi'; size = 512 }
    )
    foreach ($WorkHoursTarget in $WorkHoursTargets) {
        $WorkHoursDirectory = Join-Path $WorkHoursResources $WorkHoursTarget.directory
        New-Item -ItemType Directory -Path $WorkHoursDirectory -Force | Out-Null
        $WorkHoursBitmap = New-Object Drawing.Bitmap($WorkHoursTarget.size, $WorkHoursTarget.size)
        $WorkHoursGraphics = [Drawing.Graphics]::FromImage($WorkHoursBitmap)
        try {
            $WorkHoursGraphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $WorkHoursGraphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::HighQuality
            $WorkHoursGraphics.DrawImage($WorkHoursSource, 0, 0, $WorkHoursTarget.size, $WorkHoursTarget.size)
            if ($WorkHoursTarget.directory -eq 'drawable-nodpi') {
                $WorkHoursBitmap.Save((Join-Path $WorkHoursDirectory 'ic_launcher_art.png'), [Drawing.Imaging.ImageFormat]::Png)
            } else {
                $WorkHoursBitmap.Save((Join-Path $WorkHoursDirectory 'ic_launcher.png'), [Drawing.Imaging.ImageFormat]::Png)
                $WorkHoursRound = New-Object Drawing.Bitmap($WorkHoursTarget.size, $WorkHoursTarget.size)
                $WorkHoursRoundGraphics = [Drawing.Graphics]::FromImage($WorkHoursRound)
                $WorkHoursRoundPath = New-Object Drawing.Drawing2D.GraphicsPath
                try {
                    $WorkHoursRoundPath.AddEllipse(0, 0, $WorkHoursTarget.size, $WorkHoursTarget.size)
                    $WorkHoursRoundGraphics.SetClip($WorkHoursRoundPath)
                    $WorkHoursRoundGraphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
                    $WorkHoursRoundGraphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::HighQuality
                    $WorkHoursRoundGraphics.DrawImage($WorkHoursSource, 0, 0, $WorkHoursTarget.size, $WorkHoursTarget.size)
                    $WorkHoursRound.Save((Join-Path $WorkHoursDirectory 'ic_launcher_round.png'), [Drawing.Imaging.ImageFormat]::Png)
                } finally { $WorkHoursRoundPath.Dispose(); $WorkHoursRoundGraphics.Dispose(); $WorkHoursRound.Dispose() }
                foreach ($WorkHoursName in @('ic_launcher', 'ic_launcher_round')) {
                    $WorkHoursOldIcon = Join-Path $WorkHoursDirectory "$WorkHoursName.webp"
                    if (Test-Path -LiteralPath $WorkHoursOldIcon) { Remove-Item -LiteralPath $WorkHoursOldIcon }
                }
            }
        } finally { $WorkHoursGraphics.Dispose(); $WorkHoursBitmap.Dispose() }
    }
} finally { $WorkHoursSource.Dispose() }
Write-Output 'Launcher icons updated from the original user image.'
