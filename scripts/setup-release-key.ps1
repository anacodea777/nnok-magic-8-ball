# Run once by the owner: creates the release signing key and gives it to GitHub Actions.
# Never replaces an existing key.
$ErrorActionPreference = 'Stop'
$repo = 'anacodea777/nnok-magic-8-ball'
$dir = Join-Path $env:USERPROFILE 'android-keys'
$p12 = Join-Path $dir 'nnok-answer-ball.p12'
$pwFile = Join-Path $dir 'nnok-answer-ball.password.txt'
$openssl = 'C:\msys64\ucrt64\bin\openssl.exe'
$env:OPENSSL_CONF = 'C:/msys64/ucrt64/etc/ssl/openssl.cnf'
function Assert-Ok($what) { if ($LASTEXITCODE -ne 0) { throw "$what failed" } }

New-Item -ItemType Directory -Force $dir | Out-Null
if (-not (Test-Path $p12)) {
    $key = Join-Path $dir 'key.pem'; $cert = Join-Path $dir 'cert.pem'
    try {
        $pw = & $openssl rand -hex 24; Assert-Ok 'Password'
        [IO.File]::WriteAllText($pwFile, $pw.Trim())
        & $openssl req -x509 -newkey rsa:2048 -sha256 -days 18250 -nodes -batch -subj '/CN=NNOK Answer Ball' -keyout $key -out $cert; Assert-Ok 'Key'
        & $openssl pkcs12 -export -inkey $key -in $cert -name answerball -out $p12 -passout "file:$pwFile"; Assert-Ok 'Keystore'
    } finally { Remove-Item $key, $cert -ErrorAction SilentlyContinue }
}
[Convert]::ToBase64String([IO.File]::ReadAllBytes($p12)) | gh secret set RELEASE_KEYSTORE_B64 --repo $repo; Assert-Ok 'Secret 1'
$pw = [IO.File]::ReadAllText($pwFile)
gh secret set RELEASE_PASSWORD --repo $repo --body $pw; Assert-Ok 'Secret 2'
Write-Host "Xong! Khoa ky nam o $dir. Hay sao luu thu muc nay."
