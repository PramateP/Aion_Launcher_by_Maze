# AION V Cockpit Launcher - Local Preview & Standalone GAC Connect Server
# Built with native Windows .NET HttpListener + wattferry/gac-connect v0.5.0 crypto (Zero external dependencies!)

param(
    [int]$Port = 8787
)

$ErrorActionPreference = "Stop"
$RootDir = Split-Path -Parent $PSScriptRoot
$WebRoot = Join-Path $RootDir "web"
$SessionFile = Join-Path $PSScriptRoot ".gac-session.json"
$MaterialIntlPath = Join-Path $RootDir "android\app\src\main\assets\gac_material.pem"
$MaterialUkPath = Join-Path $RootDir "android\app\src\main\assets\gac_material_uk.pem"

# Compile .NET Framework 4.8 PKCS#8 RSA + AES-CBC + HMAC-SHA256 helper for standalone GAC Connect
$GacCryptoSource = @'
using System;
using System.Collections.Generic;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;

public static class GacCryptoHelper
{
    private static readonly char[] Alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".ToCharArray();

    private static byte[] ReadAsn1LengthBytes(byte[] data, ref int offset, out int len)
    {
        int b = data[offset++];
        if ((b & 0x80) == 0)
        {
            len = b;
        }
        else
        {
            int count = b & 0x7F;
            len = 0;
            for (int i = 0; i < count; i++)
            {
                len = (len << 8) | data[offset++];
            }
        }
        byte[] slice = new byte[len];
        Array.Copy(data, offset, slice, 0, len);
        offset += len;
        return slice;
    }

    private static byte[] ReadAsn1Element(byte[] data, ref int offset, byte expectedTag)
    {
        if (data[offset++] != expectedTag)
            throw new CryptographicException("Unexpected ASN.1 tag at offset " + (offset - 1));
        int len;
        return ReadAsn1LengthBytes(data, ref offset, out len);
    }

    private static byte[] PadOrTrim(byte[] input, int targetLen)
    {
        int start = 0;
        while (start < input.Length - 1 && input[start] == 0x00) start++;
        int usefulLen = input.Length - start;
        if (usefulLen > targetLen)
            throw new CryptographicException("ASN.1 integer larger than target length");
        byte[] outBytes = new byte[targetLen];
        Array.Copy(input, start, outBytes, targetLen - usefulLen, usefulLen);
        return outBytes;
    }

    public static RSAParameters ParsePkcs8PrivateKey(string pem)
    {
        string body = Regex.Replace(pem, "-----[A-Z ]+-----", "");
        body = Regex.Replace(body, "\\s+", "");
        byte[] pkcs8 = Convert.FromBase64String(body);

        int o = 0;
        byte[] outerSeq = ReadAsn1Element(pkcs8, ref o, 0x30);
        int so = 0;
        ReadAsn1Element(outerSeq, ref so, 0x02); // version
        ReadAsn1Element(outerSeq, ref so, 0x30); // algorithm id
        byte[] privOctet = ReadAsn1Element(outerSeq, ref so, 0x04); // privateKey OCTET STRING

        int po = 0;
        byte[] rsaSeq = ReadAsn1Element(privOctet, ref po, 0x30);
        int ro = 0;
        ReadAsn1Element(rsaSeq, ref ro, 0x02); // version
        byte[] mod = ReadAsn1Element(rsaSeq, ref ro, 0x02);
        byte[] exp = ReadAsn1Element(rsaSeq, ref ro, 0x02);
        byte[] d = ReadAsn1Element(rsaSeq, ref ro, 0x02);
        byte[] p = ReadAsn1Element(rsaSeq, ref ro, 0x02);
        byte[] q = ReadAsn1Element(rsaSeq, ref ro, 0x02);
        byte[] dp = ReadAsn1Element(rsaSeq, ref ro, 0x02);
        byte[] dq = ReadAsn1Element(rsaSeq, ref ro, 0x02);
        byte[] iq = ReadAsn1Element(rsaSeq, ref ro, 0x02);

        int modStart = 0;
        while (modStart < mod.Length - 1 && mod[modStart] == 0x00) modStart++;
        int keyBytes = mod.Length - modStart;
        int halfBytes = keyBytes / 2;

        int expStart = 0;
        while (expStart < exp.Length - 1 && exp[expStart] == 0x00) expStart++;
        byte[] expClean = new byte[exp.Length - expStart];
        Array.Copy(exp, expStart, expClean, 0, expClean.Length);

        return new RSAParameters
        {
            Modulus = PadOrTrim(mod, keyBytes),
            Exponent = expClean,
            D = PadOrTrim(d, keyBytes),
            P = PadOrTrim(p, halfBytes),
            Q = PadOrTrim(q, halfBytes),
            DP = PadOrTrim(dp, halfBytes),
            DQ = PadOrTrim(dq, halfBytes),
            InverseQ = PadOrTrim(iq, halfBytes)
        };
    }

    public static string RandomAlphaNum(int length)
    {
        byte[] buf = new byte[length];
        using (var rng = new RNGCryptoServiceProvider())
        {
            rng.GetBytes(buf);
        }
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) chars[i] = Alphabet[buf[i] % Alphabet.Length];
        return new string(chars);
    }

    public static string AesCbcEncryptBase64(byte[] key, byte[] iv, string plaintext)
    {
        using (var aes = Aes.Create())
        {
            aes.Mode = CipherMode.CBC;
            aes.Padding = PaddingMode.PKCS7;
            aes.Key = key;
            aes.IV = iv;
            using (var enc = aes.CreateEncryptor())
            {
                byte[] input = Encoding.UTF8.GetBytes(plaintext);
                byte[] output = enc.TransformFinalBlock(input, 0, input.Length);
                return Convert.ToBase64String(output);
            }
        }
    }

    public static string AesCbcDecryptBase64(byte[] key, byte[] iv, string b64)
    {
        using (var aes = Aes.Create())
        {
            aes.Mode = CipherMode.CBC;
            aes.Padding = PaddingMode.PKCS7;
            aes.Key = key;
            aes.IV = iv;
            using (var dec = aes.CreateDecryptor())
            {
                byte[] input = Convert.FromBase64String(b64);
                byte[] output = dec.TransformFinalBlock(input, 0, input.Length);
                return Encoding.UTF8.GetString(output);
            }
        }
    }

    public static string RsaEncryptPkcs1Base64(RSAParameters pub, byte[] plaintext)
    {
        using (var rsa = new RSACryptoServiceProvider())
        {
            rsa.ImportParameters(new RSAParameters { Modulus = pub.Modulus, Exponent = pub.Exponent });
            byte[] enc = rsa.Encrypt(plaintext, false);
            return Convert.ToBase64String(enc);
        }
    }

    public static byte[] RsaDecryptPkcs1(RSAParameters priv, string b64)
    {
        using (var rsa = new RSACryptoServiceProvider())
        {
            rsa.ImportParameters(priv);
            return rsa.Decrypt(Convert.FromBase64String(b64), false);
        }
    }

    public static string HmacSha256HexUpper(string secret, string message)
    {
        using (var h = new HMACSHA256(Encoding.UTF8.GetBytes(secret)))
        {
            byte[] hash = h.ComputeHash(Encoding.UTF8.GetBytes(message));
            var sb = new StringBuilder(hash.Length * 2);
            foreach (byte b in hash) sb.Append(b.ToString("X2"));
            return sb.ToString();
        }
    }
}
'@

if (-not ("GacCryptoHelper" -as [type])) {
    Add-Type -TypeDefinition $GacCryptoSource -Language CSharp
}

function Load-GacMaterial([string]$Path, $Fallback = $null) {
    $text = [System.IO.File]::ReadAllText($Path, [System.Text.Encoding]::UTF8)
    $blocks = @{}
    $bMatches = [System.Text.RegularExpressions.Regex]::Matches(
        $text,
        '#\s*@(\w+)\s*\r?\n(-----BEGIN [A-Z ]*PRIVATE KEY-----.*?-----END [A-Z ]*PRIVATE KEY-----)',
        [System.Text.RegularExpressions.RegexOptions]::Singleline
    )
    foreach ($m in $bMatches) {
        $blocks[$m.Groups[1].Value.Trim().ToLower()] = $m.Groups[2].Value
    }
    $meta = @{}
    $mMatches = [System.Text.RegularExpressions.Regex]::Matches(
        $text,
        '^#\s*(\w+):\s*(.+?)\s*$',
        [System.Text.RegularExpressions.RegexOptions]::Multiline
    )
    foreach ($m in $mMatches) {
        $meta[$m.Groups[1].Value.Trim().ToLower()] = $m.Groups[2].Value.Trim()
    }
    $mainKey = [GacCryptoHelper]::ParsePkcs8PrivateKey($blocks["main"])
    $iovKey = if ($blocks.ContainsKey("iov")) { [GacCryptoHelper]::ParsePkcs8PrivateKey($blocks["iov"]) } else { $Fallback.iov }
    $iovRespKey = if ($blocks.ContainsKey("iov_response")) { [GacCryptoHelper]::ParsePkcs8PrivateKey($blocks["iov_response"]) } else { $iovKey }
    $iovHmac = if ($meta.ContainsKey("iov_hmac")) { $meta["iov_hmac"] } else { $Fallback.iov_hmac }
    $mainHmac = $meta["main_hmac"]
    $captchaKey = if ($meta.ContainsKey("captcha_key")) { $meta["captcha_key"] } else { $Fallback.captcha_key }
    return @{
        main = $mainKey
        iov = $iovKey
        iov_response = $iovRespKey
        iov_hmac = $iovHmac
        main_hmac = $mainHmac
        captcha_key = $captchaKey
    }
}

$GacMaterials = @{}
if (Test-Path $MaterialIntlPath) {
    $GacMaterials["intl"] = Load-GacMaterial $MaterialIntlPath $null
    if (Test-Path $MaterialUkPath) {
        $GacMaterials["uk"] = Load-GacMaterial $MaterialUkPath $GacMaterials["intl"]
    }
}

$GacRegions = @{
    "TH" = @{ code="TH"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+66"; tz="Asia/Bangkok"; profile="intl" }
    "SG" = @{ code="SG"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+65"; tz="Asia/Singapore"; profile="intl" }
    "MY" = @{ code="MY"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+60"; tz="Asia/Kuala_Lumpur"; profile="intl" }
    "ID" = @{ code="ID"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+62"; tz="Asia/Jakarta"; profile="intl" }
    "PH" = @{ code="PH"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+63"; tz="Asia/Manila"; profile="intl" }
    "VN" = @{ code="VN"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+84"; tz="Asia/Ho_Chi_Minh"; profile="intl" }
    "KH" = @{ code="KH"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+855"; tz="Asia/Phnom_Penh"; profile="intl" }
    "HK" = @{ code="HK"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+852"; tz="Asia/Hong_Kong"; profile="intl" }
    "MO" = @{ code="MO"; main="sg-app-api.gac-international.com"; iov="sea-public-iov-sdk-access.gac-international.com"; tel="+853"; tz="Asia/Macau"; profile="intl" }
    "AU" = @{ code="AU"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+61"; tz="Australia/Brisbane"; profile="intl" }
    "NZ" = @{ code="NZ"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+64"; tz="Pacific/Auckland"; profile="intl" }
    "GB" = @{ code="GB"; main="app-api.aionauto.co.uk"; iov="eu-iov-sdk-access.gac-international.com"; tel="+44"; tz="Europe/London"; profile="uk" }
    "AE" = @{ code="AE"; main="sa-app-api.gac-international.com"; iov="me-iov-sdk-access.gac-international.com"; tel="+971"; tz="Asia/Dubai"; profile="intl" }
    "SA" = @{ code="SA"; main="sa-app-api.gac-international.com"; iov="me-iov-sdk-access.gac-international.com"; tel="+966"; tz="Asia/Riyadh"; profile="intl" }
    "KW" = @{ code="KW"; main="sa-app-api.gac-international.com"; iov="me-iov-sdk-access.gac-international.com"; tel="+965"; tz="Asia/Kuwait"; profile="intl" }
    "IL" = @{ code="IL"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+972"; tz="Asia/Jerusalem"; profile="intl" }
    "ES" = @{ code="ES"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+34"; tz="Europe/Madrid"; profile="intl" }
    "PT" = @{ code="PT"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+351"; tz="Europe/Lisbon"; profile="intl" }
    "GR" = @{ code="GR"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+30"; tz="Europe/Athens"; profile="intl" }
    "FI" = @{ code="FI"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+358"; tz="Europe/Helsinki"; profile="intl" }
    "PL" = @{ code="PL"; main="nl-app-api.gac-international.com"; iov="eu-iov-sdk-access.gac-international.com"; tel="+48"; tz="Europe/Warsaw"; profile="intl" }
    "BR" = @{ code="BR"; main="br-app-api.gac-international.com"; iov="sa-iov-sdk-access.gac-international.com"; tel="+55"; tz="America/Sao_Paulo"; profile="intl" }
    "MX" = @{ code="MX"; main="br-app-api.gac-international.com"; iov="sa-iov-sdk-access.gac-international.com"; tel="+52"; tz="America/Mexico_City"; profile="intl" }
    "RU" = @{ code="RU"; main="ru-app-api.gac-international.com"; iov="ru-iov-sdk-access.gac-international.com"; tel="+7"; tz="Europe/Moscow"; profile="intl" }
}

$script:PendingCaptcha = $null
$script:VerifyCodeTicket = $null
$script:LastGacRequestMs = 0L

function Get-GacRegion([string]$Code) {
    $k = if ([string]::IsNullOrWhiteSpace($Code)) { "TH" } else { $Code.Trim().ToUpper() }
    if ($GacRegions.ContainsKey($k)) { return $GacRegions[$k] }
    return $GacRegions["TH"]
}

function Load-GacSession {
    if (Test-Path $SessionFile) {
        try {
            $raw = [System.IO.File]::ReadAllText($SessionFile, [System.Text.Encoding]::UTF8)
            return ($raw | ConvertFrom-Json)
        } catch {}
    }
    return [pscustomobject]@{ region="TH"; expired=$false }
}

function Save-GacSession($Obj) {
    $json = $Obj | ConvertTo-Json -Depth 10 -Compress
    [System.IO.File]::WriteAllText($SessionFile, $json, (New-Object System.Text.UTF8Encoding($false)))
}

function Is-GacAuthenticated($S) {
    if (-not $S -or $S.expired -eq $true) { return $false }
    $hasIov = (-not [string]::IsNullOrWhiteSpace($S.token)) -and (-not [string]::IsNullOrWhiteSpace($S.refreshToken))
    $hasMain = -not [string]::IsNullOrWhiteSpace($S.mainToken)
    return ($hasIov -or $hasMain)
}

function Get-LocalMobile([string]$Raw, [string]$CountryTel) {
    $compact = ($Raw -replace '[\s()\-]', '')
    if ($compact -notmatch '^(?:\+|00)?[0-9]+$') {
        throw "กรุณากรอกเบอร์มือถือเป็นตัวเลขเท่านั้น เช่น 0812345678"
    }
    $digits = $compact
    $prefix = $CountryTel.TrimStart('+')
    if ($compact.StartsWith('+') -or $compact.StartsWith('00')) {
        $digits = if ($compact.StartsWith('+')) { $compact.Substring(1) } else { $compact.Substring(2) }
        if (-not $digits.StartsWith($prefix)) {
            throw "รหัสประเทศในเบอร์โทรไม่ตรงกับภูมิภาคที่เลือก ($CountryTel)"
        }
        $digits = $digits.Substring($prefix.Length)
    } elseif ($CountryTel -eq '+66' -and $digits.StartsWith('66') -and $digits.Length -eq 11) {
        $digits = $digits.Substring(2)
    }
    $digits = $digits.TrimStart('0')
    if ([string]::IsNullOrEmpty($digits)) {
        throw "เบอร์มือถือว่างเปล่า"
    }
    return $digits
}

function New-GacEnvelope([string]$BodyJson, $PubKey, [int]$KeySize = 32) {
    $keyStr = [GacCryptoHelper]::RandomAlphaNum($KeySize)
    $ivStr = [GacCryptoHelper]::RandomAlphaNum(16)
    $keyBytes = [System.Text.Encoding]::UTF8.GetBytes($keyStr)
    $ivBytes = [System.Text.Encoding]::UTF8.GetBytes($ivStr)
    $encData = [GacCryptoHelper]::AesCbcEncryptBase64($keyBytes, $ivBytes, $BodyJson)
    $keyIvBytes = [System.Text.Encoding]::UTF8.GetBytes($keyStr + "@DS@" + $ivStr)
    $encKey = [GacCryptoHelper]::RsaEncryptPkcs1Base64($PubKey, $keyIvBytes)
    $wrapper = '{"encryptKey":"' + $encKey + '","encryptData":"' + $encData + '"}'
    return @{ wrapper=$wrapper; key=$keyBytes; iv=$ivBytes }
}

function Open-GacEnvelope($OuterObj, $PrivKey) {
    if (-not $OuterObj.encryptKey -or -not $OuterObj.encryptData) { return $null }
    try {
        $unwrapped = [System.Text.Encoding]::UTF8.GetString([GacCryptoHelper]::RsaDecryptPkcs1($PrivKey, [string]$OuterObj.encryptKey))
        $idx = $unwrapped.IndexOf("@DS@")
        if ($idx -le 0) { return $null }
        $k = [System.Text.Encoding]::UTF8.GetBytes($unwrapped.Substring(0, $idx))
        $iv = [System.Text.Encoding]::UTF8.GetBytes($unwrapped.Substring($idx + 4))
        $plain = [GacCryptoHelper]::AesCbcDecryptBase64($k, $iv, [string]$OuterObj.encryptData)
        return ($plain | ConvertFrom-Json)
    } catch {
        return $null
    }
}

function Invoke-GacGateway([string]$HostName, [string]$Path, [string]$WrapperJson, [hashtable]$Headers, $DecryptKey) {
    $nowMs = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    $gap = $nowMs - $script:LastGacRequestMs
    if ($gap -ge 0 -and $gap -lt 1000) {
        Start-Sleep -Milliseconds (1000 - $gap)
    }
    $script:LastGacRequestMs = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()

    [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.SecurityProtocolType]::Tls12
    $url = "https://$HostName$Path"
    $webReq = [System.Net.HttpWebRequest]::Create($url)
    $webReq.Method = "POST"
    $webReq.AllowAutoRedirect = $false
    $webReq.Timeout = 20000
    $webReq.ReadWriteTimeout = 20000
    $webReq.ContentType = "application/json; charset=utf-8"
    $webReq.UserAgent = "Dart/3.7 (dart:io)"
    foreach ($k in $Headers.Keys) {
        if ($k -ne "content-type" -and $k -ne "user-agent") {
            $webReq.Headers.Add($k, [string]$Headers[$k])
        }
    }
    $bodyBytes = [System.Text.Encoding]::UTF8.GetBytes($WrapperJson)
    $webReq.ContentLength = $bodyBytes.Length
    $rs = $webReq.GetRequestStream()
    $rs.Write($bodyBytes, 0, $bodyBytes.Length)
    $rs.Close()

    try {
        $webRes = $webReq.GetResponse()
        $sr = New-Object System.IO.StreamReader($webRes.GetResponseStream(), [System.Text.Encoding]::UTF8)
        $rawText = $sr.ReadToEnd()
        $sr.Close()
        $webRes.Close()
    } catch [System.Net.WebException] {
        $er = $_.Exception.Response
        if (-not $er) { throw "ไม่สามารถเชื่อมต่อเซิร์ฟเวอร์ GAC ($HostName) ได้" }
        $sr = New-Object System.IO.StreamReader($er.GetResponseStream(), [System.Text.Encoding]::UTF8)
        $errText = $sr.ReadToEnd()
        $sr.Close()
        $status = [int]$er.StatusCode
        $er.Close()
        if ($status -eq 429) { throw "GAC API จำกัดความถี่ (HTTP 429) กรุณารอสักครู่" }
        throw "HTTP $status จาก $Path"
    }

    $outer = $rawText | ConvertFrom-Json
    if ($outer.PSObject.Properties["encryptData"] -or $outer.PSObject.Properties["encryptKey"]) {
        $plain = Open-GacEnvelope $outer $DecryptKey
        if (-not $plain) { throw "ถอดรหัสคำตอบจาก GAC ไม่สำเร็จ ($Path)" }
        return $plain
    }
    return $outer
}

function Invoke-GacMain([string]$RegionCode, [string]$Path, [string]$BodyJson, [string]$Authorization = "") {
    $cfg = Get-GacRegion $RegionCode
    $mat = $GacMaterials[$cfg.profile]
    if (-not $mat) { throw "ไม่พบไฟล์กุญแจ GAC ($($cfg.profile))" }
    $env = New-GacEnvelope $BodyJson $mat.main 32
    $ts = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds().ToString()
    $rid = (Get-Random -Minimum 0 -Maximum 100000000).ToString("D8")
    $headers = @{
        "user-agent" = "Dart/3.7 (dart:io)"
        "fnc-app-type" = "android"
        "locale" = "en"
        "fnc-fnc-os-version-type" = "2.0.25"
        "fnc-app-id" = "app-android"
        "fnc-timestamp" = $ts
        "region" = $cfg.code
        "fnc-client-timezone" = $cfg.tz
        "fnc-requestId" = $rid
        "content-type" = "application/json; charset=utf-8"
    }
    if (-not [string]::IsNullOrWhiteSpace($Authorization)) {
        $headers["Authorization"] = $Authorization
    }
    # Sorted keys: body, fnc-app-id, fnc-requestId, fnc-timestamp
    $canonical = "body$($env.wrapper)fnc-app-idapp-androidfnc-requestId${rid}fnc-timestamp${ts}"
    $headers["sig"] = [GacCryptoHelper]::HmacSha256HexUpper($mat.main_hmac, $canonical)
    return Invoke-GacGateway $cfg.main "/gateway/v1$Path" $env.wrapper $headers $mat.main
}

function Invoke-GacIov([string]$RegionCode, [string]$Path, [string]$BodyJson, [string]$Token = "", [string]$SensitiveVin = "") {
    $cfg = Get-GacRegion $RegionCode
    $mat = $GacMaterials[$cfg.profile]
    if (-not $mat) { throw "ไม่พบไฟล์กุญแจ GAC ($($cfg.profile))" }
    $iovAppId = if ($cfg.profile -eq "uk") { "3" } else { "2" }
    $keySize = if ($cfg.profile -eq "uk") { 24 } else { 32 }
    $env = New-GacEnvelope $BodyJson $mat.iov_response $keySize
    $ts = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds().ToString()
    $rid = (Get-Random -Minimum 0 -Maximum 100000000).ToString("D8")
    $headers = @{
        "user-agent" = "Dart/3.7 (dart:io)"
        "fnc-app-type" = "android"
        "locale" = "en"
        "fnc-fnc-os-version-type" = "2.0.25"
        "fnc-request-id" = $rid
        "content-type" = "application/json; charset=utf-8"
        "fnc-version" = "v1"
        "fnc-app-id" = $iovAppId
        "fnc-timestamp" = $ts
        "fnc-icv-timezone" = $cfg.tz
    }
    if (-not [string]::IsNullOrWhiteSpace($Token)) { $headers["token"] = $Token }
    if (-not [string]::IsNullOrWhiteSpace($SensitiveVin)) {
        $headers["vin"] = [GacCryptoHelper]::AesCbcEncryptBase64($env.key, $env.iv, $SensitiveVin)
        $headers["fnc-sensitive-fields"] = "vin"
    }
    # Sorted keys: body, fnc-app-id, fnc-request-id, fnc-timestamp, fnc-version
    $canonical = "body$($env.wrapper)fnc-app-id${iovAppId}fnc-request-id${rid}fnc-timestamp${ts}fnc-versionv1"
    $headers["sig"] = [GacCryptoHelper]::HmacSha256HexUpper($mat.iov_hmac, $canonical)
    return Invoke-GacGateway $cfg.iov "/gateway$Path" $env.wrapper $headers $mat.iov_response
}

function Write-JsonResponse($Res, [int]$StatusCode, $PayloadObj) {
    $json = $PayloadObj | ConvertTo-Json -Depth 12 -Compress
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
    $Res.ContentType = "application/json; charset=utf-8"
    $Res.StatusCode = $StatusCode
    $Res.ContentLength64 = $bytes.Length
    $Res.OutputStream.Write($bytes, 0, $bytes.Length)
}

function Read-JsonBody($Req) {
    if (-not $Req.HasEntityBody) { return [pscustomobject]@{} }
    $sr = New-Object System.IO.StreamReader($Req.InputStream, [System.Text.Encoding]::UTF8)
    $txt = $sr.ReadToEnd()
    $sr.Close()
    if ([string]::IsNullOrWhiteSpace($txt)) { return [pscustomobject]@{} }
    return ($txt | ConvertFrom-Json)
}

function Establish-IovSession([string]$RegionCode, $Session) {
    $ssoBody = '{"serviceId":"AIA-TSP"}'
    $ssoResp = Invoke-GacMain $RegionCode "/iam/sso/login/sec" $ssoBody ([string]$Session.mainToken)
    $ticket = if ($ssoResp.data -is [string]) { [string]$ssoResp.data } elseif ($ssoResp.data.value) { [string]$ssoResp.data.value } else { "" }
    if ($ssoResp.success -ne $true -or [string]::IsNullOrWhiteSpace($ticket)) {
        throw "แลก SSO Ticket ไม่สำเร็จ: $($ssoResp.msg)"
    }
    $iovResp = Invoke-GacIov $RegionCode "/sso/login" ('{"ticket":"' + $ticket + '"}')
    $d = $iovResp.data
    if ($iovResp.success -eq $false -or -not $d.token -or -not $d.refreshToken -or -not $d.expireTime -or -not $d.rexpireTime) {
        throw "เปิดเซสชัน IoV ไม่สำเร็จ: $($iovResp.msg)"
    }
    $Session | Add-Member -NotePropertyName token -NotePropertyValue ([string]$d.token) -Force
    $Session | Add-Member -NotePropertyName refreshToken -NotePropertyValue ([string]$d.refreshToken) -Force
    $Session | Add-Member -NotePropertyName expireTime -NotePropertyValue ([long]$d.expireTime) -Force
    $Session | Add-Member -NotePropertyName rexpireTime -NotePropertyValue ([long]$d.rexpireTime) -Force
    $Session | Add-Member -NotePropertyName expired -NotePropertyValue $false -Force
}

function Ensure-IovToken([string]$StaleToken = "") {
    $s = Load-GacSession
    if ($s.expired -eq $true) { throw "Session หมดอายุแล้ว กรุณาล็อกอินใหม่" }
    $now = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    $curTok = [string]$s.token
    $exp = if ($s.expireTime) { [long]$s.expireTime } else { 0L }
    if ([string]::IsNullOrEmpty($StaleToken) -and -not [string]::IsNullOrWhiteSpace($curTok) -and $exp -gt ($now + 5000)) { return $s }
    if (-not [string]::IsNullOrEmpty($StaleToken) -and $curTok -ne $StaleToken -and $exp -gt ($now + 5000)) { return $s }

    $region = if ($s.region) { [string]$s.region } else { "TH" }
    $refTok = [string]$s.refreshToken
    $rexp = if ($s.rexpireTime) { [long]$s.rexpireTime } else { 0L }
    $authExpired = $false
    if ([string]::IsNullOrWhiteSpace($refTok) -or $rexp -le $now) {
        $authExpired = $true
    } else {
        $resp = Invoke-GacIov $region "/refresh/token" ('{"refreshToken":"' + $refTok + '"}')
        if ([string]$resp.code -eq "ACCOUNT.0015") {
            $authExpired = $true
        } elseif ($resp.success -eq $false) {
            throw "GAC ปฏิเสธการต่ออายุ Token ($($resp.code)) — คงเซสชันเดิมไว้"
        } else {
            $d = $resp.data
            if ($d.token -and $d.refreshToken -and $d.expireTime -and $d.rexpireTime) {
                $s.token = [string]$d.token
                $s.refreshToken = [string]$d.refreshToken
                $s.expireTime = [long]$d.expireTime
                $s.rexpireTime = [long]$d.rexpireTime
                $s.expired = $false
                Save-GacSession $s
                return $s
            }
            throw "คำตอบต่ออายุ Token ไม่สมบูรณ์ — คงเซสชันเดิมไว้"
        }
    }
    if ($authExpired) {
        try {
            Establish-IovSession $region $s
            Save-GacSession $s
            return $s
        } catch {
            $s.token = ""
            $s.refreshToken = ""
            $s.expired = $true
            Save-GacSession $s
            throw "Session หมดอายุแล้ว กรุณาล็อกอินใหม่"
        }
    }
    return $s
}

function Start-FreshCaptcha([string]$RegionCode) {
    $cfg = Get-GacRegion $RegionCode
    $resp = Invoke-GacMain $cfg.code "/support/api/captcha/v1/get/sec" '{"captchaType":"blockPuzzle"}'
    if ($resp.success -ne $true -or -not $resp.data) {
        throw "ไม่สามารถโหลดจิ๊กซอว์จาก GAC ($($cfg.main)): $($resp.msg)"
    }
    $script:PendingCaptcha = @{
        region = $cfg.code
        token = [string]$resp.data.token
        secretKey = [string]$resp.data.secretKey
        background = [string]$resp.data.originalImageBase64
        piece = [string]$resp.data.jigsawImageBase64
    }
    return @{
        ok = $true
        region = $cfg.code
        mainHost = $cfg.main
        iovHost = $cfg.iov
        background = $script:PendingCaptcha.background
        piece = $script:PendingCaptcha.piece
        width = 310
        height = 155
        pieceWidth = 47
        maxX = 263
    }
}

$Listener = New-Object System.Net.HttpListener
$Prefix = "http://localhost:$Port/"
$Listener.Prefixes.Add($Prefix)
$Listener.Start()

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  GAC AION V Cockpit Launcher & Standalone GAC Server" -ForegroundColor Cyan
Write-Host "  Serving UI at    : $Prefix" -ForegroundColor Green
Write-Host "  Standalone GAC   : ${Prefix}api/gac/* (wattferry v0.5.0)" -ForegroundColor Yellow
Write-Host "  Keys Loaded      : $($GacMaterials.Keys -join ', ')" -ForegroundColor Yellow
Write-Host "  Web Root         : $WebRoot" -ForegroundColor Gray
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

        $Res.Headers.Add("Access-Control-Allow-Origin", "*")
        $Res.Headers.Add("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        $Res.Headers.Add("Access-Control-Allow-Headers", "*")

        if ($Req.HttpMethod -eq "OPTIONS") {
            $Res.StatusCode = 204
            $Res.Close()
            continue
        }

        $LocalPath = $Req.Url.LocalPath

        # Standalone GAC Connect API endpoints (wattferry/gac-connect v0.5.0)
        if ($LocalPath.StartsWith("/api/gac/")) {
            try {
                switch ($LocalPath) {
                    "/api/gac/session" {
                        $s = Load-GacSession
                        $cfg = Get-GacRegion ([string]$s.region)
                        Write-JsonResponse $Res 200 @{
                            ok = $true
                            standalone = ($GacMaterials.Count -gt 0)
                            authenticated = (Is-GacAuthenticated $s)
                            expired = [bool]$s.expired
                            region = $cfg.code
                            telCode = $cfg.tel
                            mainHost = $cfg.main
                            iovHost = $cfg.iov
                            mobile = [string]$s.mobile
                            vin = [string]$s.vin
                            vehicles = if ($s.vehicles) { @($s.vehicles) } else { @() }
                        }
                    }
                    "/api/gac/start-captcha" {
                        $b = Read-JsonBody $Req
                        $out = Start-FreshCaptcha ([string]$b.region)
                        Write-JsonResponse $Res 200 $out
                    }
                    "/api/gac/request-sms" {
                        $b = Read-JsonBody $Req
                        $cfg = Get-GacRegion ([string]$b.region)
                        if (-not $script:PendingCaptcha) {
                            $fresh = Start-FreshCaptcha $cfg.code
                            Write-JsonResponse $Res 200 @{ ok=$false; retryPuzzle=$true; newCaptcha=$fresh; error="กรุณาเลื่อนจิ๊กซอว์ชุดใหม่" }
                            break
                        }
                        $mobile = Get-LocalMobile ([string]$b.phone) $cfg.tel
                        $x = [Math]::Max(0, [Math]::Min(263, [int]$b.x))
                        $ptJson = '{"x":' + $x + ',"y":5}'
                        $sk = $script:PendingCaptcha.secretKey
                        $sepIdx = $sk.IndexOf("@DS@")
                        if ($sepIdx -le 0) { throw "Captcha secretKey ไม่ใช่รูปแบบ key@DS@iv" }
                        $ck = [System.Text.Encoding]::UTF8.GetBytes($sk.Substring(0, $sepIdx))
                        $civ = [System.Text.Encoding]::UTF8.GetBytes($sk.Substring($sepIdx + 4))
                        $ptEnc = [GacCryptoHelper]::AesCbcEncryptBase64($ck, $civ, $ptJson)
                        $tkEnc = [GacCryptoHelper]::AesCbcEncryptBase64($ck, $civ, ($script:PendingCaptcha.token + "---" + $ptJson))

                        $checkBody = @{ captchaType="blockPuzzle"; pointJson=$ptEnc; token=$script:PendingCaptcha.token } | ConvertTo-Json -Compress
                        $checkResp = Invoke-GacMain $cfg.code "/support/api/captcha/v1/check/sec" $checkBody
                        if ($checkResp.success -ne $true) {
                            $fresh = $null
                            try { $fresh = Start-FreshCaptcha $cfg.code } catch {}
                            Write-JsonResponse $Res 200 @{ ok=$false; retryPuzzle=$true; newCaptcha=$fresh; error="ตำแหน่งจิ๊กซอว์ยังไม่ตรง ($($checkResp.msg)) — โหลดภาพชุดใหม่แล้ว" }
                            break
                        }
                        $smsBody = @{
                            msgBizCode="userLogin"; countryTelCode=$cfg.tel; mobile=$mobile; email=""
                            captchaType="blockPuzzle"; captchaTicket=$tkEnc; captchaRandomStr=$ptEnc; type=1; sendType=$null
                        } | ConvertTo-Json -Compress
                        $smsResp = Invoke-GacMain $cfg.code "/support/api/message/verify-code/sms/send-verify-code/sec" $smsBody
                        $smsCode = [string]$smsResp.code
                        if ($smsResp.success -ne $true -or -not $smsResp.data.verifyCodeTicket) {
                            if ($smsCode -eq "6110" -or $smsCode -eq "6111") {
                                $fresh = $null
                                try { $fresh = Start-FreshCaptcha $cfg.code } catch {}
                                Write-JsonResponse $Res 200 @{ ok=$false; retryPuzzle=$true; newCaptcha=$fresh; error="ตั๋ว Captcha ไม่ถูกต้อง ($smsCode) — โหลดภาพชุดใหม่แล้ว" }
                            } else {
                                Write-JsonResponse $Res 200 @{ ok=$false; retryPuzzle=$false; loginRefused=$true; error="ส่ง SMS OTP ไม่สำเร็จ: $($smsResp.msg)" }
                            }
                            break
                        }
                        $script:VerifyCodeTicket = [string]$smsResp.data.verifyCodeTicket
                        Write-JsonResponse $Res 200 @{ ok=$true; region=$cfg.code; message="ตรวจสอบจิ๊กซอว์ผ่านแล้ว! GAC ส่ง OTP ไปยัง $($cfg.tel) $mobile" }
                    }
                    "/api/gac/login-sms" {
                        $b = Read-JsonBody $Req
                        if ([string]::IsNullOrWhiteSpace($script:VerifyCodeTicket)) {
                            throw "กรุณายืนยันจิ๊กซอว์และขอรับ SMS OTP ก่อน"
                        }
                        $cfg = Get-GacRegion ([string]$b.region)
                        $mobile = Get-LocalMobile ([string]$b.phone) $cfg.tel
                        $code = ([string]$b.code).Trim()
                        $loginBody = @{
                            verifyCodeTicket=$script:VerifyCodeTicket; verifyCode=$code; type=1
                            countryTelCode=$cfg.tel; mobile=$mobile; email=""
                            protocolList=@("COMMON_PRIVACY_POLICY", "COMMON_USER_AGREEMENT")
                        } | ConvertTo-Json -Compress
                        $loginResp = Invoke-GacMain $cfg.code "/iam/api/user/login/code/sec" $loginBody
                        if ($loginResp.success -ne $true -or -not $loginResp.data.token) {
                            Write-JsonResponse $Res 200 @{ ok=$false; error="รหัส OTP ไม่ถูกต้องหรือหมดอายุ: $($loginResp.msg)" }
                            break
                        }
                        $session = [pscustomobject]@{
                            region = $cfg.code
                            mobile = "$($cfg.tel) $mobile"
                            mainToken = [string]$loginResp.data.token
                            mainRefreshToken = [string]$loginResp.data.refreshToken
                            expired = $false
                            vin = ""
                            vehicles = @()
                        }
                        Establish-IovSession $cfg.code $session
                        Save-GacSession $session
                        # Best-effort account token rotation
                        try {
                            $rotBody = ('{"refreshToken":"' + $session.mainRefreshToken + '"}')
                            $rotResp = Invoke-GacMain $cfg.code "/iam/api/user/token/refresh/sec" $rotBody $session.mainToken
                            if ($rotResp.success -eq $true -and $rotResp.data.token) {
                                $session.mainToken = [string]$rotResp.data.token
                                if ($rotResp.data.refreshToken) { $session.mainRefreshToken = [string]$rotResp.data.refreshToken }
                                Save-GacSession $session
                            }
                        } catch {}
                        # Fetch bound vehicles
                        $vehList = @()
                        try {
                            $vResp = Invoke-GacMain $cfg.code "/icv/api/my-vehicle/list/sec" "{}" $session.mainToken
                            if ($vResp.success -eq $true -and $vResp.data) {
                                $rawArr = @()
                                if ($vResp.data.bindVehicles) { $rawArr += @($vResp.data.bindVehicles) }
                                if ($vResp.data.authorizedVehicles) { $rawArr += @($vResp.data.authorizedVehicles) }
                                foreach ($r in $rawArr) {
                                    $vin = [string]$r.vin
                                    if (-not $vin) { continue }
                                    $m = if ($r.vehStyleName) { [string]$r.vehStyleName } elseif ($r.vehicleType) { [string]$r.vehicleType } else { "AION" }
                                    if ($m -eq "1") { $m = "AION V" }
                                    $vehList += @{ vin=$vin; plate=[string]$r.plateNo; model=$m; color=[string]$r.vehicleColor; isDefault=[bool]$r.defaultFlag }
                                }
                            }
                            $session.vehicles = $vehList
                            if ($vehList.Count -gt 0) { $session.vin = $vehList[0].vin }
                            Save-GacSession $session
                        } catch {}
                        $script:VerifyCodeTicket = $null
                        $script:PendingCaptcha = $null
                        Write-JsonResponse $Res 200 @{
                            ok=$true; region=$cfg.code; mobile=$session.mobile; vin=$session.vin; vehicles=$vehList
                            message="ล็อกอิน GAC International ($($cfg.code)) สำเร็จ! พบรถ $($vehList.Count) คัน"
                        }
                    }
                    "/api/gac/vehicles" {
                        $s = Load-GacSession
                        if (-not $s.mainToken) { Write-JsonResponse $Res 200 @{ ok=$false; error="ยังไม่ได้ล็อกอิน GAC" }; break }
                        $cfg = Get-GacRegion ([string]$s.region)
                        $vResp = Invoke-GacMain $cfg.code "/icv/api/my-vehicle/list/sec" "{}" ([string]$s.mainToken)
                        if ($vResp.success -ne $true -and ([string]$vResp.code -eq "4402" -or [string]$vResp.code -eq "4421") -and $s.mainRefreshToken) {
                            $rot = Invoke-GacMain $cfg.code "/iam/api/user/token/refresh/sec" ('{"refreshToken":"' + $s.mainRefreshToken + '"}') ([string]$s.mainToken)
                            if ($rot.success -eq $true -and $rot.data.token) {
                                $s.mainToken = [string]$rot.data.token
                                if ($rot.data.refreshToken) { $s.mainRefreshToken = [string]$rot.data.refreshToken }
                                Save-GacSession $s
                                $vResp = Invoke-GacMain $cfg.code "/icv/api/my-vehicle/list/sec" "{}" ([string]$s.mainToken)
                            }
                        }
                        if ($vResp.success -ne $true) { Write-JsonResponse $Res 200 @{ ok=$false; error="ดึงรายชื่อรถไม่สำเร็จ: $($vResp.msg)" }; break }
                        $vehList = @()
                        $rawArr = @()
                        if ($vResp.data.bindVehicles) { $rawArr += @($vResp.data.bindVehicles) }
                        if ($vResp.data.authorizedVehicles) { $rawArr += @($vResp.data.authorizedVehicles) }
                        foreach ($r in $rawArr) {
                            if (-not $r.vin) { continue }
                            $m = if ($r.vehStyleName) { [string]$r.vehStyleName } elseif ($r.vehicleType) { [string]$r.vehicleType } else { "AION" }
                            if ($m -eq "1") { $m = "AION V" }
                            $vehList += @{ vin=[string]$r.vin; plate=[string]$r.plateNo; model=$m; color=[string]$r.vehicleColor; isDefault=[bool]$r.defaultFlag }
                        }
                        $s.vehicles = $vehList
                        Save-GacSession $s
                        Write-JsonResponse $Res 200 @{ ok=$true; vehicles=$vehList }
                    }
                    "/api/gac/status" {
                        $b = Read-JsonBody $Req
                        $s = Ensure-IovToken
                        $vin = if ($b.vin) { [string]$b.vin } else { [string]$s.vin }
                        if ([string]::IsNullOrWhiteSpace($vin)) { Write-JsonResponse $Res 200 @{ ok=$false; error="ไม่พบ VIN" }; break }
                        $cfg = Get-GacRegion ([string]$s.region)
                        $resp = Invoke-GacIov $cfg.code "/iov-vehicle-gateway/v1/platform/vehicle/access_gateway/get_vehicle_status" ('{"vin":"' + $vin + '"}') ([string]$s.token) $vin
                        if ([string]$resp.code -eq "SDK.GATE.0007") {
                            $s = Ensure-IovToken ([string]$s.token)
                            $resp = Invoke-GacIov $cfg.code "/iov-vehicle-gateway/v1/platform/vehicle/access_gateway/get_vehicle_status" ('{"vin":"' + $vin + '"}') ([string]$s.token) $vin
                        }
                        if ($resp.success -eq $false -or -not $resp.data.results -or $resp.data.results.Count -eq 0) {
                            Write-JsonResponse $Res 200 @{ ok=$false; error="GAC ปฏิเสธการอ่านสถานะรถ: $($resp.msg)" }
                            break
                        }
                        $r = $resp.data.results[0]
                        $drv = if ($r.drivingOverviewAccessors -and $r.drivingOverviewAccessors.Count -gt 0) { $r.drivingOverviewAccessors[0] } else { $null }
                        $chg = if ($r.chargingAccessors -and $r.chargingAccessors.Count -gt 0) { $r.chargingAccessors[0] } else { $null }
                        $env = if ($r.environmentAccessors -and $r.environmentAccessors.Count -gt 0) { $r.environmentAccessors[0] } else { $null }
                        $bat = if ($r.batteryAccessors -and $r.batteryAccessors.Count -gt 0) { $r.batteryAccessors[0] } else { $null }
                        $statusOut = @{
                            vin = $vin
                            online = if ($null -ne $resp.data.online) { [bool]($resp.data.online -eq $true -or $resp.data.online -eq 1) } else { $true }
                            updatedMs = if ($resp.data.updateTime) { [long]$resp.data.updateTime } else { [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() }
                        }
                        if ($drv) {
                            if ($null -ne $drv.remainElectricityPercentage) { $statusOut.soc = [Math]::Round([double]$drv.remainElectricityPercentage * 100, 1) }
                            if ($null -ne $drv.remainVoyageCourse) { $statusOut.rangeKm = [Math]::Round([double]$drv.remainVoyageCourse) }
                            if ($null -ne $drv.totalVoyageCourse -and [double]$drv.totalVoyageCourse -gt 0) { $statusOut.odometerKm = [Math]::Round([double]$drv.totalVoyageCourse) }
                            if ($null -ne $drv.averageElectricityConsumption -and ($null -eq $drv.electricityConsumptionUnit -or [int]$drv.electricityConsumptionUnit -eq 0)) {
                                $statusOut.consumptionKwh100 = [Math]::Round([double]$drv.averageElectricityConsumption, 1)
                            }
                        }
                        if ($chg -and $null -ne $chg.chargingStatus) {
                            $statusOut.isCharging = ([int]$chg.chargingStatus -eq 2)
                        }
                        if ($env) {
                            if ($null -ne $env.temperatureInsideCar) { $statusOut.cabinTempC = [double]$env.temperatureInsideCar }
                            if ($null -ne $env.temperatureOutsideCar) { $statusOut.outsideTempC = [double]$env.temperatureOutsideCar }
                        }
                        if ($bat) {
                            if ($null -ne $bat.voltage) { $statusOut.auxVoltage = [double]$bat.voltage }
                            if ($null -ne $bat.temperature) { $statusOut.batteryTempC = [double]$bat.temperature }
                        }
                        $tpms = @{}
                        $slotMap = @{ 1="fl"; 2="fr"; 3="rl"; 4="rr" }
                        if ($r.tyreAccessors) {
                            foreach ($t in $r.tyreAccessors) {
                                $idx = [int]$t.tyre
                                if ($slotMap.ContainsKey($idx)) {
                                    $item = @{}
                                    if ($null -ne $t.pressure -and [double]$t.pressure -ge 0) {
                                        $item.pressureKpa = [double]$t.pressure
                                        $item.psi = [Math]::Round([double]$t.pressure * 0.1450377, 1)
                                    }
                                    if ($null -ne $t.temperature -and -not ([double]$t.pressure -eq -1 -and [double]$t.temperature -eq -1)) {
                                        $item.tempC = [Math]::Round([double]$t.temperature)
                                    }
                                    $tpms[$slotMap[$idx]] = $item
                                }
                            }
                        }
                        $statusOut.tpms = $tpms
                        Write-JsonResponse $Res 200 @{ ok=$true; status=$statusOut }
                    }
                    "/api/gac/select-vin" {
                        $b = Read-JsonBody $Req
                        $s = Load-GacSession
                        $s | Add-Member -NotePropertyName vin -NotePropertyValue ([string]$b.vin).Trim() -Force
                        Save-GacSession $s
                        Write-JsonResponse $Res 200 @{ ok=$true; vin=$s.vin }
                    }
                    "/api/gac/logout" {
                        $script:PendingCaptcha = $null
                        $script:VerifyCodeTicket = $null
                        if (Test-Path $SessionFile) { Remove-Item $SessionFile -Force }
                        Write-JsonResponse $Res 200 @{ ok=$true }
                    }
                    default {
                        Write-JsonResponse $Res 404 @{ ok=$false; error="Unknown endpoint: $LocalPath" }
                    }
                }
            } catch {
                Write-JsonResponse $Res 200 @{ ok=$false; error=$_.Exception.Message }
            }
            $Res.Close()
            continue
        }

        # Direct APK Download endpoint (/download-apk or /AION-V-Cockpit-Launcher-v*.apk)
        if ($LocalPath -eq "/download-apk" -or $LocalPath -like "/AION-V-Cockpit-Launcher-v*.apk") {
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
