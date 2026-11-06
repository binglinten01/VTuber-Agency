$toolRoot = Join-Path $PSScriptRoot '../.tools'
$jdk = Get-ChildItem "$toolRoot/java" -Directory -ErrorAction Stop | Select-Object -First 1
$maven = Get-ChildItem "$toolRoot/maven" -Directory -ErrorAction Stop | Select-Object -First 1
$env:JAVA_HOME = $jdk.FullName
$env:MAVEN_HOME = $maven.FullName
$env:Path = "$env:JAVA_HOME/bin;$env:MAVEN_HOME/bin;$toolRoot/postgresql/pgsql/bin;$env:Path"
