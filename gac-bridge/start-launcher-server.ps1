# AION V Cockpit Launcher - Local Preview & GAC Cloud CORS Bridge Server
# Built with native Windows .NET HttpListener (Zero external dependencies required!)

param(
    [int]$Port = 8787
)

$ErrorActionPreference = "Stop"
$WebRoot = Join-Path (Split-Path -Parent $PSScriptRoot) "web"

$Listener = New-Object System.Net.HttpListener
$Prefix = "http://localhost:$Port/"
$Listener.Prefixes.Add($Prefix)
$Listener.Start()

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  GAC AION V Cockpit Launcher & API Bridge Server" -ForegroundColor Cyan
Write-Host "  Serving UI at : $Prefix" -ForegroundColor Green
Write-Host "  GAC Proxy URL : ${Prefix}proxy?url=<encoded_gac_url>" -ForegroundColor Yellow
Write-Host "  Web Root      : $WebRoot" -ForegroundColor Gray
Write-Host "==========================================================" -ForegroundColor Cyan

$MimeTypes = @{
    ".html" = "text/html; charset=utf-8"
    ".css"  = "text/css; charset=utf-8"
    ".js"   = "application/javascript; charset=utf-8"
    ".json" = "application/json; charset=utf-8"
    ".png"  = "image/png"
    ".webp" = "image/webp"
    ".jpg"  = "image/jpeg"
    ".jpeg" = "image/jpeg"
    ".svg"  = "image/svg+xml"
    ".ico"  = "image/x-icon"
    ".webmanifest" = "application/manifest+json"
}

try {
    while ($Listener.IsListening) {
        $Context = $Listener.GetContext()
        $Req = $Context.Request
        $Res = $Context.Response

        # Add CORS headers so Web/PWA can talk freely
        $Res.Headers.Add("Access-Control-Allow-Origin", "*")
        $Res.Headers.Add("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        $Res.Headers.Add("Access-Control-Allow-Headers", "*")

        if ($Req.HttpMethod -eq "OPTIONS") {
            $Res.StatusCode = 204
            $Res.Close()
            continue
        }

        $LocalPath = $Req.Url.LocalPath

        # Direct APK Download endpoint (/download-apk or /AION-V-Cockpit-Launcher-v*.apk)
        if ($LocalPath -eq "/download-apk" -or $LocalPath -like "/AION-V-Cockpit-Launcher-v*.apk") {
            $RootDir = Split-Path -Parent $PSScriptRoot
            $LatestApk = Get-ChildItem -Path $RootDir -Filter "AION-V-Cockpit-Launcher-v*.apk" -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
            if ($LatestApk -and (Test-Path $LatestApk.FullName -PathType Leaf)) {
                $Bytes = [System.IO.File]::ReadAllBytes($LatestApk.FullName)
                $ApkFileName = $LatestApk.Name
                $Res.ContentType = "application/vnd.android.package-archive"
                $Res.Headers.Add("Content-Disposition", "attachment; filename=`"$ApkFileName`"")
                $Res.StatusCode = 200
                $Res.ContentLength64 = $Bytes.Length
                if ($Req.HttpMethod -ne "HEAD") {
                    $Res.OutputStream.Write($Bytes, 0, $Bytes.Length)
                }
            } else {
                $Res.StatusCode = 404
                $NotFound = [System.Text.Encoding]::UTF8.GetBytes("APK not built yet")
                $Res.OutputStream.Write($NotFound, 0, $NotFound.Length)
            }
            $Res.Close()
            continue
        }

        # Built-in GAC Cloud API Proxy endpoint (/proxy?url=...)
        if ($LocalPath -eq "/proxy") {
            $TargetUrl = $Req.QueryString["url"]
            if ([string]::IsNullOrWhiteSpace($TargetUrl)) {
                $Res.StatusCode = 400
                $ErrBytes = [System.Text.Encoding]::UTF8.GetBytes('{"error":"Missing url query parameter"}')
                $Res.OutputStream.Write($ErrBytes, 0, $ErrBytes.Length)
                $Res.Close()
                continue
            }

            try {
                [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.SecurityProtocolType]::Tls12
                $WebReq = [System.Net.HttpWebRequest]::Create($TargetUrl)
                $WebReq.Method = $Req.HttpMethod
                $WebReq.ContentType = "application/json"
                $WebReq.UserAgent = "okhttp/4.11.0 AION-TH/2.4.0"

                foreach ($HeaderKey in @("Authorization", "token", "X-App-Package", "X-Region", "X-Device-Id", "X-VIN", "X-Request-Id", "X-Signature", "X-Timestamp", "Accept-Language")) {
                    $Val = $Req.Headers[$HeaderKey]
                    if (-not [string]::IsNullOrWhiteSpace($Val)) {
                        $WebReq.Headers.Add($HeaderKey, $Val)
                    }
                }

                if ($Req.HttpMethod -eq "POST" -and $Req.HasEntityBody) {
                    $Reader = New-Object System.IO.StreamReader($Req.InputStream)
                    $BodyStr = $Reader.ReadToEnd()
                    $BodyBytes = [System.Text.Encoding]::UTF8.GetBytes($BodyStr)
                    $ReqStream = $WebReq.GetRequestStream()
                    $ReqStream.Write($BodyBytes, 0, $BodyBytes.Length)
                    $ReqStream.Close()
                }

                $WebRes = $WebReq.GetResponse()
                $ResStream = $WebRes.GetResponseStream()
                $ResReader = New-Object System.IO.StreamReader($ResStream)
                $JsonOut = $ResReader.ReadToEnd()
                $OutBytes = [System.Text.Encoding]::UTF8.GetBytes($JsonOut)

                $Res.ContentType = "application/json; charset=utf-8"
                $Res.StatusCode = [int]$WebRes.StatusCode
                $Res.OutputStream.Write($OutBytes, 0, $OutBytes.Length)
                $WebRes.Close()
            } catch [System.Net.WebException] {
                $ErrResp = $_.Exception.Response
                if ($ErrResp) {
                    $Res.StatusCode = [int]$ErrResp.StatusCode
                    $ErrStream = $ErrResp.GetResponseStream()
                    $ErrReader = New-Object System.IO.StreamReader($ErrStream)
                    $RawErrBody = $ErrReader.ReadToEnd()
                    $ErrBytes = [System.Text.Encoding]::UTF8.GetBytes($RawErrBody)
                    $Res.ContentType = "application/json; charset=utf-8"
                    $Res.OutputStream.Write($ErrBytes, 0, $ErrBytes.Length)
                    $ErrResp.Close()
                } else {
                    $Res.StatusCode = 502
                    $Msg = $_.Exception.Message -replace '"', '\"'
                    $ErrBytes = [System.Text.Encoding]::UTF8.GetBytes("{`"error`":`"$Msg`"}")
                    $Res.ContentType = "application/json; charset=utf-8"
                    $Res.OutputStream.Write($ErrBytes, 0, $ErrBytes.Length)
                }
            } catch {
                $Res.StatusCode = 502
                $Msg = $_.Exception.Message -replace '"', '\"'
                $ErrBytes = [System.Text.Encoding]::UTF8.GetBytes("{`"error`":`"$Msg`"}")
                $Res.ContentType = "application/json; charset=utf-8"
                $Res.OutputStream.Write($ErrBytes, 0, $ErrBytes.Length)
            }
            $Res.Close()
            continue
        }

        # Static file serving from web/
        if ($LocalPath -eq "/") { $LocalPath = "/index.html" }
        $SafeRel = $LocalPath.TrimStart("/").Replace("/", "\")
        $FullPath = Join-Path $WebRoot $SafeRel

        if (Test-Path $FullPath -PathType Leaf) {
            $Ext = [System.IO.Path]::GetExtension($FullPath).ToLower()
            $Res.ContentType = if ($MimeTypes.ContainsKey($Ext)) { $MimeTypes[$Ext] } else { "application/octet-stream" }
            $Res.Headers.Add("Cache-Control", "no-store, no-cache, must-revalidate")
            $Bytes = [System.IO.File]::ReadAllBytes($FullPath)
            $Res.StatusCode = 200
            $Res.ContentLength64 = $Bytes.Length
            if ($Req.HttpMethod -ne "HEAD") {
                $Res.OutputStream.Write($Bytes, 0, $Bytes.Length)
            }
        } else {
            $Res.StatusCode = 404
            $NotFound = [System.Text.Encoding]::UTF8.GetBytes("404 Not Found: $LocalPath")
            $Res.OutputStream.Write($NotFound, 0, $NotFound.Length)
        }
        $Res.Close()
    }
} finally {
    $Listener.Stop()
}
