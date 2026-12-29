# Lance Fuseki sur http://localhost:3030
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$jar = Join-Path $root 'tools\apache-jena-fuseki-6.4.0\fuseki-server.jar'
if (-not (Test-Path $jar)) { throw 'Fuseki absent : lancer d''abord scripts\setup.ps1' }

Set-Location $root
New-Item -ItemType Directory -Force 'fuseki\run' | Out-Null
$env:FUSEKI_BASE = Join-Path $root 'fuseki\run\base'
$env:FUSEKI_HOME = Split-Path $jar -Parent
& java -Xmx2G -jar $jar --localhost --config=fuseki\config.ttl
