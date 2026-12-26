# Generates Android Adaptive Icon foreground, legacy rounded-square mipmaps,
# round launcher mipmaps, and Web/PWA icon-512.png from tools/icon_source.jpg.
param(
    [string]$SourcePath = (Join-Path $PSScriptRoot "icon_source.jpg")
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$RootDir = Split-Path -Parent $PSScriptRoot
$ResDir = Join-Path $RootDir "android\app\src\main\res"
$WebAssetsDir = Join-Path $RootDir "web\assets"

if (-not (Test-Path $SourcePath)) {
    throw "Source icon not found: $SourcePath"
}

function New-RoundedRectPath([float]$x, [float]$y, [float]$w, [float]$h, [float]$r) {
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2.0
    $path.AddArc($x, $y, $d, $d, 180, 90)
    $path.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $path.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $path.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $path.CloseFigure()
    return $path
}

function Set-HighQuality([System.Drawing.Graphics]$g) {
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
}

function New-FeatheredInnerBitmap([System.Drawing.Bitmap]$src, [int]$cx, [int]$cy, [int]$cw, [int]$ch, [int]$outSize) {
    $dst = New-Object System.Drawing.Bitmap($outSize, $outSize, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($dst)
    Set-HighQuality $g
    $g.Clear([System.Drawing.Color]::Transparent)
    $srcRect = New-Object System.Drawing.Rectangle($cx, $cy, $cw, $ch)
    $dstRect = New-Object System.Drawing.Rectangle(0, 0, $outSize, $outSize)
    $g.DrawImage($src, $dstRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
    $g.Dispose()

    # Smooth alpha feather strictly on outer 3% border so "AION LAUNCHER" stays 100% crisp
    $featherPx = [Math]::Max(4.0, $outSize * 0.03)
    $cornerR = $outSize * 0.21

    $rect = New-Object System.Drawing.Rectangle(0, 0, $outSize, $outSize)
    $bmpData = $dst.LockBits($rect, [System.Drawing.Imaging.ImageLockMode]::ReadWrite, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $byteCount = [Math]::Abs($bmpData.Stride) * $outSize
    $bytes = New-Object byte[] $byteCount
    [System.Runtime.InteropServices.Marshal]::Copy($bmpData.Scan0, $bytes, 0, $byteCount)

    $half = $outSize / 2.0
    $boxHalf = $half - $cornerR
    for ($y = 0; $y -lt $outSize; $y++) {
        $rowOff = $y * $bmpData.Stride
        $dy = [Math]::Abs(($y + 0.5) - $half)
        for ($x = 0; $x -lt $outSize; $x++) {
            $dx = [Math]::Abs(($x + 0.5) - $half)
            # Signed distance to rounded box (negative inside)
            $qx = [Math]::Max($dx - $boxHalf, 0.0)
            $qy = [Math]::Max($dy - $boxHalf, 0.0)
            $outside = [Math]::Sqrt($qx * $qx + $qy * $qy)
            $insideDist = if ($outside -gt 0) { -($outside - $cornerR) } else { $cornerR - [Math]::Max($dx - $boxHalf, $dy - $boxHalf) }

            if ($insideDist -lt $featherPx) {
                $alphaFactor = [Math]::Max(0.0, [Math]::Min(1.0, $insideDist / $featherPx))
                # Smoothstep curve for seamless edge fade
                $alphaFactor = $alphaFactor * $alphaFactor * (3.0 - 2.0 * $alphaFactor)
                $idx = $rowOff + ($x * 4) + 3
                $bytes[$idx] = [byte][Math]::Round($bytes[$idx] * $alphaFactor)
            }
        }
    }

    [System.Runtime.InteropServices.Marshal]::Copy($bytes, 0, $bmpData.Scan0, $byteCount)
    $dst.UnlockBits($bmpData)
    return $dst
}

function Save-CardRoundedPng([System.Drawing.Bitmap]$src, [int]$cx, [int]$cy, [int]$cw, [int]$ch, [int]$size, [float]$radiusFrac, [string]$outPath) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    Set-HighQuality $g
    $g.Clear([System.Drawing.Color]::Transparent)

    $clip = New-RoundedRectPath 0 0 $size $size ($size * $radiusFrac)
    $g.SetClip($clip)
    $srcRect = New-Object System.Drawing.Rectangle($cx, $cy, $cw, $ch)
    $dstRect = New-Object System.Drawing.Rectangle(0, 0, $size, $size)
    $g.DrawImage($src, $dstRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
    $g.ResetClip()
    $clip.Dispose()
    $g.Dispose()

    $dir = Split-Path -Parent $outPath
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

function Save-RoundPng([System.Drawing.Bitmap]$feathered, [int]$size, [float]$innerFrac, [string]$outPath) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    Set-HighQuality $g
    $g.Clear([System.Drawing.Color]::Transparent)

    $clip = New-Object System.Drawing.Drawing2D.GraphicsPath
    $clip.AddEllipse(0, 0, $size, $size)
    $g.SetClip($clip)

    $topCol = [System.Drawing.Color]::FromArgb(255, 0x29, 0x32, 0x43)
    $botCol = [System.Drawing.Color]::FromArgb(255, 0x17, 0x20, 0x2B)
    $gradRect = New-Object System.Drawing.RectangleF(0, 0, $size, $size)
    $brush = New-Object System.Drawing.Drawing2D.LinearGradientBrush($gradRect, $topCol, $botCol, 90.0)
    $g.FillRectangle($brush, 0, 0, $size, $size)
    $brush.Dispose()

    $drawSize = [float]($size * $innerFrac)
    $offset = [float](($size - $drawSize) / 2.0)
    $g.DrawImage($feathered, $offset, $offset, $drawSize, $drawSize)

    $g.ResetClip()
    $clip.Dispose()
    $g.Dispose()

    $dir = Split-Path -Parent $outPath
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

function Save-AdaptiveForegroundPng([System.Drawing.Bitmap]$feathered, [int]$size, [float]$safeFrac, [string]$outPath) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    Set-HighQuality $g
    $g.Clear([System.Drawing.Color]::Transparent)

    $drawSize = [float]($size * $safeFrac)
    $offset = [float](($size - $drawSize) / 2.0)
    $g.DrawImage($feathered, $offset, $offset, $drawSize, $drawSize)
    $g.Dispose()

    $dir = Split-Path -Parent $outPath
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

$src = New-Object System.Drawing.Bitmap($SourcePath)
try {
    # Crop exact icon card (strips surrounding dark grid mockup)
    # Full card with bevel border: x=172, y=172, w=680, h=680
    # Inner artwork (no outer bevel seam for adaptive foreground): x=186, y=186, w=652, h=652
    $featheredInner = New-FeatheredInnerBitmap $src 179 179 666 666 512

    $densities = @(
        @{ name = "mipmap-mdpi";    legacy = 48;  fg = 108 },
        @{ name = "mipmap-hdpi";    legacy = 72;  fg = 162 },
        @{ name = "mipmap-xhdpi";   legacy = 96;  fg = 216 },
        @{ name = "mipmap-xxhdpi";  legacy = 144; fg = 324 },
        @{ name = "mipmap-xxxhdpi"; legacy = 192; fg = 432 }
    )

    foreach ($d in $densities) {
        $dir = Join-Path $ResDir $d.name
        Save-AdaptiveForegroundPng $featheredInner $d.fg 0.66 (Join-Path $dir "ic_launcher_foreground.png")
        Save-CardRoundedPng $src 172 172 680 680 $d.legacy 0.22 (Join-Path $dir "ic_launcher.png")
        Save-RoundPng $featheredInner $d.legacy 0.82 (Join-Path $dir "ic_launcher_round.png")
        Write-Host "Generated $($d.name): fg=$($d.fg)px, legacy=$($d.legacy)px, round=$($d.legacy)px"
    }

    # Web / PWA high-res icon
    Save-CardRoundedPng $src 172 172 680 680 512 0.22 (Join-Path $WebAssetsDir "icon-512.png")
    Write-Host "Generated web/assets/icon-512.png (512px)"

    $featheredInner.Dispose()
} finally {
    $src.Dispose()
}
