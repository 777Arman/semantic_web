# Telecharge Apache Jena Fuseki dans tools (rien n'est installe au niveau du systeme)
# Maven : le wrapper mvnw.cmd s'en charge
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$version = '6.4.0'
$tools = Join-Path (Split-Path $PSScriptRoot -Parent) 'tools'
$target = Join-Path $tools "apache-jena-fuseki-$version"
if (Test-Path (Join-Path $target 'fuseki-server.jar')) {
    Write-Host "Fuseki $version deja present."
    exit 0
}

New-Item -ItemType Directory -Force $tools | Out-Null
$zip = Join-Path $tools "apache-jena-fuseki-$version.zip"
$name = "jena/binaries/apache-jena-fuseki-$version.zip"
# dlcdn ne garde que la derniere version : repli sur archive.apache.org ensuite
$base = 'https://dlcdn.apache.org'
try { Invoke-WebRequest -UseBasicParsing "$base/$name" -OutFile $zip }
catch {
    $base = 'https://archive.apache.org/dist'
    Invoke-WebRequest -UseBasicParsing "$base/$name" -OutFile $zip
}

$checksumFile = "$zip.sha512"
Invoke-WebRequest -UseBasicParsing "$base/$name.sha512" -OutFile $checksumFile
$expected = ((Get-Content $checksumFile -Raw).Trim() -split '\s+')[0]
$actual = (Get-FileHash $zip -Algorithm SHA512).Hash
if ($actual -ne $expected) { throw "Somme SHA-512 incorrecte pour $zip" }

Expand-Archive $zip -DestinationPath $tools -Force
Remove-Item $zip, $checksumFile
Write-Host "Fuseki $version installe dans $target"
