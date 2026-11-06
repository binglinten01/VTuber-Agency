$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$toolRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../.tools'))
New-Item -ItemType Directory -Force $toolRoot | Out-Null
function Install-Archive($Name, $Url, $Marker) {
    $destination = Join-Path $toolRoot $Name
    if (Test-Path "$destination/$Marker") { Write-Host "$Name already installed"; return }
    $archive = Join-Path $toolRoot "$Name.zip"
    Write-Host "Downloading $Name"
    Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile $archive
    Expand-Archive -LiteralPath $archive -DestinationPath $destination -Force
    Write-Host "Installed $Name"
}
Install-Archive java 'https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse' '*/bin/java.exe'
Install-Archive maven 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.zip' '*/bin/mvn.cmd'
Install-Archive postgresql 'https://get.enterprisedb.com/postgresql/postgresql-17.11-3-windows-x64-binaries.zip' 'pgsql/bin/psql.exe'
. "$PSScriptRoot/env.ps1"
java -version
mvn -version
psql --version
