$ErrorActionPreference = 'Stop'
$hashes = @{
    '7jtvrmVP'='79D5A72D6FBA3B3799AB69B87B4652D1A59EAFFE555522CC2922552A965CB540'
    WhVSA0mW='21745A2BA2CB41FF6E59F8A8453D14C887C02C1B1205B4D5E073D8AEE5F61B6A'
    PITgFMUu='83A87BACC2763047466EC01C0231A423DB302B5ACBB870D384AA26936CBBE050'
    IyVyrKj8='A309A4FB25B0EBDCA071F1691B038165FB7D22ADF6914B6456990DC47B11EB47'
}
New-Item -ItemType Directory -Force "$PSScriptRoot/libs" | Out-Null
foreach ($id in $hashes.Keys) {
    $path = "$PSScriptRoot/libs/$id.jar"
    if (!(Test-Path $path)) {
        $release = Invoke-RestMethod "https://api.modrinth.com/v2/version/$id"
        Invoke-WebRequest $release.files[0].url -OutFile $path
    }
    if ((Get-FileHash $path -Algorithm SHA256).Hash -ne $hashes[$id]) { throw "Invalid hash for $id" }
}
