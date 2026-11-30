$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
$keystore = Join-Path $env:USERPROFILE '.config\tanalista\release.jks'
if (-not (Test-Path $keystore)) { throw "Chave nao encontrada: $keystore" }

$variaveis = @(
    'TANALISTA_KEYSTORE_PATH',
    'TANALISTA_KEYSTORE_PASSWORD',
    'TANALISTA_KEY_ALIAS',
    'TANALISTA_KEY_PASSWORD'
)
if ($variaveis | Where-Object { Test-Path "Env:$_" }) {
    throw 'Ja existem variaveis de assinatura neste terminal. Use um terminal limpo.'
}

$store = Read-Host 'Senha do keystore' -AsSecureString
$key = Read-Host 'Senha da chave (repita a do keystore se forem iguais)' -AsSecureString
Push-Location $raiz
try {
    $env:TANALISTA_KEYSTORE_PATH = $keystore
    $env:TANALISTA_KEY_ALIAS = 'tanalista'
    $env:TANALISTA_KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new('', $store).Password
    $env:TANALISTA_KEY_PASSWORD = [System.Net.NetworkCredential]::new('', $key).Password
    & .\gradlew.bat :composeApp:assembleSignedRelease --no-configuration-cache --no-daemon
    if ($LASTEXITCODE -ne 0) { throw 'Build assinado falhou; nao distribua o APK.' }
    Write-Output 'APK: composeApp/build/outputs/apk/release/composeApp-release.apk'
    Write-Output 'Verifique a assinatura com apksigner conforme docs/release-android.md.'
} finally {
    foreach ($variavel in $variaveis) {
        Remove-Item "Env:$variavel" -ErrorAction SilentlyContinue
    }
    $store = $null
    $key = $null
    Pop-Location
}
