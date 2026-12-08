# KEY2 런처 · 툴킷 정식(릴리스) 빌드
# 비밀번호는 이 창에서만 묻고, 이 PowerShell 프로세스 안에서만 쓰고 지웁니다(파일에 저장하지 않음).
# 사용: PowerShell에서  D:\PJH_Personal_Works\KEY2-Apps\key2-toolkit\tools\build-release.ps1
$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$keystore = Join-Path (Split-Path -Parent $repo) 'keys\key2-release.jks'
$expected = '650bd1c07424443bfe82cca159c6ca9b857e4cc7f00c2d098727ca339667ae9e'   # 지금까지 릴리스한 APK의 서명 인증서
$unity = 'C:\Program Files\Unity\Hub\Editor\6000.0.58f2\Editor\Data\PlaybackEngines\AndroidPlayer'
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = Join-Path $unity 'OpenJDK' }
$apksigner = Join-Path $unity 'SDK\build-tools\34.0.0\apksigner.bat'
if (-not (Test-Path $keystore)) { throw "키 파일이 없습니다: $keystore" }

$secure = Read-Host '키 저장소 비밀번호' -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    $env:KEY2_RELEASE_KEYSTORE = $keystore
    $env:KEY2_RELEASE_KEY_ALIAS = 'indicator'
    $env:KEY2_RELEASE_STORE_PASSWORD = $plain
    $env:KEY2_RELEASE_KEY_PASSWORD = $plain   # PKCS12: 키 비밀번호 = 저장소 비밀번호
    Push-Location $repo
    try { & .\gradlew.bat assembleRelease; if ($LASTEXITCODE -ne 0) { throw '빌드 실패' } } finally { Pop-Location }
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    Remove-Item Env:KEY2_RELEASE_STORE_PASSWORD, Env:KEY2_RELEASE_KEY_PASSWORD -ErrorAction SilentlyContinue
    $plain = $null
}

$dist = Join-Path (Split-Path -Parent $repo) 'dist'
foreach ($app in @(@{m='launcher'; n='KEY2-Launcher'}, @{m='toolkit'; n='KEY2-Toolkit'})) {
    $apk = Join-Path $repo "$($app.m)\build\outputs\apk\release\$($app.m)-release.apk"
    $version = (Select-String -Path (Join-Path $repo "$($app.m)\build.gradle") -Pattern "versionName '(.+)'").Matches[0].Groups[1].Value
    $certs = & $apksigner verify --print-certs $apk 2>&1 | Out-String
    if ($certs -notmatch $expected) { throw "$($app.n): 서명이 지금까지의 릴리스와 다릅니다. 업데이트가 설치되지 않으니 올리지 마세요." }
    $out = Join-Path $dist "$($app.n)-$version.apk"
    Copy-Item $apk $out -Force
    Write-Host "OK  $out  (서명이 기존 릴리스와 같음)"
}
