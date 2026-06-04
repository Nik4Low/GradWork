$ErrorActionPreference = "Stop"
$env:MAVEN_HOME = if ($env:MAVEN_HOME) { $env:MAVEN_HOME } else { "C:\Tools\apache-maven-3.9.16" }
$env:Path = "$env:MAVEN_HOME\bin;$env:Path"
Set-Location $PSScriptRoot\..
mvn test
