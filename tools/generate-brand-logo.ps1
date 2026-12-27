param(
    [string]$SourcePoster = "C:\Users\prama\.gemini\antigravity\brain\c9601b6c-506e-444f-995a-8c3dfbfe73c0\.user_uploaded\media_1798351123380_d034cfd0.jpg",
    [string]$CropSheet = "D:\MazeLauncher\tools\logo_source_crops.png",
    [string]$AndroidOut = "D:\MazeLauncher\android\app\src\main\res\drawable\gac_aion_v_602_luxury_logo.png",
    [string]$WebOut = "D:\MazeLauncher\web\assets\gac-aion-v-602-luxury-logo.png",
    [string]$PreviewOut = "C:\Users\prama\.gemini\antigravity\brain\c9601b6c-506e-444f-995a-8c3dfbfe73c0\scratch\logo_verify_preview.png"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

Add-Type -AssemblyName System.Drawing

$csSource = @"
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;

public static class BrandLogoExtractor
{
    public static Bitmap ExtractWhiteLogo(Bitmap src)
    {
        int w = src.Width;
        int h = src.Height;
        Bitmap argb = new Bitmap(w, h, PixelFormat.Format32bppArgb);
        using (Graphics g = Graphics.FromImage(argb))
        {
            g.DrawImage(src, new Rectangle(0, 0, w, h), 0, 0, w, h, GraphicsUnit.Pixel);
        }

        Rectangle rect = new Rectangle(0, 0, w, h);
        BitmapData data = argb.LockBits(rect, ImageLockMode.ReadWrite, PixelFormat.Format32bppArgb);
        int byteCount = Math.Abs(data.Stride) * h;
        byte[] pixels = new byte[byteCount];
        Marshal.Copy(data.Scan0, pixels, 0, byteCount);

        int stride = data.Stride;
        int[] lum = new int[w * h];
        bool[] seed = new bool[w * h];
        for (int y = 0; y < h; y++)
        {
            int row = y * stride;
            for (int x = 0; x < w; x++)
            {
                int idx = row + x * 4;
                int b = pixels[idx];
                int gr = pixels[idx + 1];
                int r = pixels[idx + 2];
                int l = (299 * r + 587 * gr + 114 * b) / 1000;
                int pIdx = y * w + x;
                lum[pIdx] = l;
                seed[pIdx] = (l >= 145);
            }
        }

        // 4px dilation halo around bright glyph cores to preserve smooth anti-aliased edges
        // while completely rejecting background sky & isolated stars (max lum ~108)
        bool[] mask = new bool[w * h];
        int halo = 4;
        for (int y = 0; y < h; y++)
        {
            int y0 = Math.Max(0, y - halo);
            int y1 = Math.Min(h - 1, y + halo);
            for (int x = 0; x < w; x++)
            {
                int x0 = Math.Max(0, x - halo);
                int x1 = Math.Min(w - 1, x + halo);
                bool hit = false;
                for (int ny = y0; ny <= y1 && !hit; ny++)
                {
                    int nrow = ny * w;
                    for (int nx = x0; nx <= x1; nx++)
                    {
                        if (seed[nrow + nx]) { hit = true; break; }
                    }
                }
                mask[y * w + x] = hit;
            }
        }

        int minX = w, maxX = -1, minY = h, maxY = -1;
        for (int y = 0; y < h; y++)
        {
            int row = y * stride;
            for (int x = 0; x < w; x++)
            {
                int pIdx = y * w + x;
                int idx = row + x * 4;
                if (!mask[pIdx])
                {
                    pixels[idx] = 255;
                    pixels[idx + 1] = 255;
                    pixels[idx + 2] = 255;
                    pixels[idx + 3] = 0;
                }
                else
                {
                    double t = (lum[pIdx] - 20.0) / (240.0 - 20.0);
                    if (t < 0.0) t = 0.0;
                    if (t > 1.0) t = 1.0;
                    int alpha = (int)Math.Round(Math.Pow(t, 0.90) * 255.0);
                    if (alpha < 6) alpha = 0;
                    pixels[idx] = 255;
                    pixels[idx + 1] = 255;
                    pixels[idx + 2] = 255;
                    pixels[idx + 3] = (byte)alpha;
                    if (alpha > 0)
                    {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
        }

        Marshal.Copy(pixels, 0, data.Scan0, byteCount);
        argb.UnlockBits(data);

        if (maxX < minX || maxY < minY)
        {
            return argb;
        }
        int tw = maxX - minX + 1;
        int th = maxY - minY + 1;
        Bitmap trimmed = new Bitmap(tw, th, PixelFormat.Format32bppArgb);
        using (Graphics g = Graphics.FromImage(trimmed))
        {
            g.DrawImage(argb, new Rectangle(0, 0, tw, th), minX, minY, tw, th, GraphicsUnit.Pixel);
        }
        argb.Dispose();
        return trimmed;
    }

    public static Bitmap TrimWithMargin(Bitmap src, int margin)
    {
        int w = src.Width;
        int h = src.Height;
        BitmapData data = src.LockBits(new Rectangle(0, 0, w, h), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
        int byteCount = Math.Abs(data.Stride) * h;
        byte[] pixels = new byte[byteCount];
        Marshal.Copy(data.Scan0, pixels, 0, byteCount);
        int stride = data.Stride;
        src.UnlockBits(data);

        int minX = w, maxX = -1, minY = h, maxY = -1;
        for (int y = 0; y < h; y++)
        {
            int row = y * stride;
            for (int x = 0; x < w; x++)
            {
                byte a = pixels[row + x * 4 + 3];
                if (a > 0)
                {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        if (maxX < minX || maxY < minY) return new Bitmap(src);
        int cw = maxX - minX + 1;
        int ch = maxY - minY + 1;
        Bitmap outBmp = new Bitmap(cw + margin * 2, ch + margin * 2, PixelFormat.Format32bppArgb);
        using (Graphics g = Graphics.FromImage(outBmp))
        {
            g.Clear(Color.Transparent);
            g.DrawImage(src, new Rectangle(margin, margin, cw, ch), minX, minY, cw, ch, GraphicsUnit.Pixel);
        }
        return outBmp;
    }

    public static Bitmap TintSolid(Bitmap src, Color color)
    {
        int w = src.Width;
        int h = src.Height;
        Bitmap dst = new Bitmap(w, h, PixelFormat.Format32bppArgb);
        BitmapData sd = src.LockBits(new Rectangle(0, 0, w, h), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
        BitmapData dd = dst.LockBits(new Rectangle(0, 0, w, h), ImageLockMode.WriteOnly, PixelFormat.Format32bppArgb);
        int n = Math.Abs(sd.Stride) * h;
        byte[] sp = new byte[n];
        byte[] dp = new byte[n];
        Marshal.Copy(sd.Scan0, sp, 0, n);
        for (int i = 0; i < n; i += 4)
        {
            dp[i] = color.B;
            dp[i + 1] = color.G;
            dp[i + 2] = color.R;
            dp[i + 3] = sp[i + 3];
        }
        Marshal.Copy(dp, 0, dd.Scan0, n);
        src.UnlockBits(sd);
        dst.UnlockBits(dd);
        return dst;
    }
}
"@

Add-Type -TypeDefinition $csSource -ReferencedAssemblies System.Drawing

# 1. Build reusable lossless crop sheet if not present yet
if (-not (Test-Path $CropSheet)) {
    if (-not (Test-Path $SourcePoster)) {
        throw "Neither $CropSheet nor $SourcePoster exists."
    }
    $poster = [System.Drawing.Bitmap]::new($SourcePoster)
    $sheet = [System.Drawing.Bitmap]::new(1100, 260, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $gs = [System.Drawing.Graphics]::FromImage($sheet)
    $gs.Clear([System.Drawing.Color]::FromArgb(255, 3, 20, 35))
    # Top strip: raw (G) GAC crop
    $gs.DrawImage($poster, (New-Object System.Drawing.Rectangle 0, 0, 296, 72), 50, 44, 296, 72, [System.Drawing.GraphicsUnit]::Pixel)
    # Bottom strip: raw AION V 602 LUXURY crop
    $gs.DrawImage($poster, (New-Object System.Drawing.Rectangle 0, 80, 1076, 166), 248, 262, 1076, 166, [System.Drawing.GraphicsUnit]::Pixel)
    $gs.Dispose()
    $poster.Dispose()
    $sheetDir = Split-Path -Parent $CropSheet
    if (-not (Test-Path $sheetDir)) { New-Item -ItemType Directory -Path $sheetDir -Force | Out-Null }
    $sheet.Save($CropSheet, [System.Drawing.Imaging.ImageFormat]::Png)
    $sheet.Dispose()
    Write-Host "SAVED_CROP_SHEET=$CropSheet"
}

# 2. Load raw crops from reusable sheet
$sheetIn = [System.Drawing.Bitmap]::new($CropSheet)
$gacRaw = $sheetIn.Clone((New-Object System.Drawing.Rectangle 0, 0, 296, 72), [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$aionRaw = $sheetIn.Clone((New-Object System.Drawing.Rectangle 0, 80, 1076, 166), [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$sheetIn.Dispose()

# 3. Extract crisp white transparent glyph bitmaps
$gacTrim = [BrandLogoExtractor]::ExtractWhiteLogo($gacRaw)
$aionTrim = [BrandLogoExtractor]::ExtractWhiteLogo($aionRaw)
$gacRaw.Dispose()
$aionRaw.Dispose()
Write-Host "GAC_TRIM=$($gacTrim.Width)x$($gacTrim.Height)"
Write-Host "AION_TRIM=$($aionTrim.Width)x$($aionTrim.Height)"

# 4. Compose high-res horizontal lockup: [ (G) GAC | AION V 602 LUXURY ]
$gacTargetH = 86
$gacTargetW = [int][Math]::Round($gacTrim.Width * ($gacTargetH / [double]$gacTrim.Height))
$divX = 8 + $gacTargetW + 28
$aionX = $divX + 30
$canvasW = $aionX + $aionTrim.Width + 16
$canvasH = [Math]::Max($aionTrim.Height + 16, 170)

$lockupRaw = [System.Drawing.Bitmap]::new($canvasW, $canvasH, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($lockupRaw)
$g.Clear([System.Drawing.Color]::Transparent)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality

$aionY = 6
$gacY = $aionY + ($aionTrim.Height - $gacTargetH) - 5
$g.DrawImage($gacTrim, (New-Object System.Drawing.Rectangle 8, $gacY, $gacTargetW, $gacTargetH))

$pen = [System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(130, 255, 255, 255), 3.0)
$g.DrawLine($pen, $divX, ($aionY + 56), $divX, ($aionY + $aionTrim.Height - 4))
$pen.Dispose()

$g.DrawImage($aionTrim, (New-Object System.Drawing.Rectangle $aionX, $aionY, $aionTrim.Width, $aionTrim.Height))
$g.Dispose()
$gacTrim.Dispose()
$aionTrim.Dispose()

# Tight trim with crisp 6px transparent margin
$finalBmp = [BrandLogoExtractor]::TrimWithMargin($lockupRaw, 6)
$lockupRaw.Dispose()

foreach ($outPath in @($AndroidOut, $WebOut)) {
    $dir = Split-Path -Parent $outPath
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $finalBmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    Write-Host "WROTE=$outPath SIZE=$($finalBmp.Width)x$($finalBmp.Height) BYTES=$((Get-Item $outPath).Length)"
}

# 5. Generate visual verification composite preview (Dark, Light tinted, 23px & 17px actual UI heights)
if ($PreviewOut) {
    $prevDir = Split-Path -Parent $PreviewOut
    if (-not (Test-Path $prevDir)) { New-Item -ItemType Directory -Path $prevDir -Force | Out-Null }
    $pw = 1040; $ph = 440
    $prev = [System.Drawing.Bitmap]::new($pw, $ph, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $gp = [System.Drawing.Graphics]::FromImage($prev)
    $gp.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $gp.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $gp.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality

    $darkBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(255, 20, 28, 37))
    $lightBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(255, 255, 255, 255))
    $gp.FillRectangle($darkBrush, 0, 0, $pw, 175)
    $gp.FillRectangle($lightBrush, 0, 175, $pw, 175)
    $gp.FillRectangle($darkBrush, 0, 350, $pw, 90)
    $darkBrush.Dispose()
    $lightBrush.Dispose()

    $ratio = $finalBmp.Width / [double]$finalBmp.Height
    $bigH = 98; $bigW = [int][Math]::Round($bigH * $ratio)
    $gp.DrawImage($finalBmp, (New-Object System.Drawing.Rectangle 40, 38, $bigW, $bigH))

    $tinted = [BrandLogoExtractor]::TintSolid($finalBmp, [System.Drawing.Color]::FromArgb(255, 19, 27, 34))
    $gp.DrawImage($tinted, (New-Object System.Drawing.Rectangle 40, 213, $bigW, $bigH))
    $tinted.Dispose()

    # Actual UI sizes: 23px (Full Cockpit) and 17px (Split Mode)
    $h23 = 23; $w23 = [int][Math]::Round($h23 * $ratio)
    $h17 = 17; $w17 = [int][Math]::Round($h17 * $ratio)
    $gp.DrawImage($finalBmp, (New-Object System.Drawing.Rectangle 40, 382, $w23, $h23))
    $gp.DrawImage($finalBmp, (New-Object System.Drawing.Rectangle 360, 385, $w17, $h17))

    $gp.Dispose()
    $prev.Save($PreviewOut, [System.Drawing.Imaging.ImageFormat]::Png)
    $prev.Dispose()
    Write-Host "WROTE_PREVIEW=$PreviewOut"
}

$aspect = [Math]::Round(($finalBmp.Width / [double]$finalBmp.Height), 5)
Write-Host "FINAL_DIMENSIONS=$($finalBmp.Width)x$($finalBmp.Height) ASPECT=$aspect"
$finalBmp.Dispose()
