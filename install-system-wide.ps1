$ErrorActionPreference = 'Stop'
$jdk = 'G:\banking-ledger\tools\jdk21\jdk-21.0.13.1+2'
$maven = 'G:\banking-ledger\tools\maven\apache-maven-3.10.3'
$jdkBin = Join-Path $jdk 'bin'
$mavenBin = Join-Path $maven 'bin'
if (!(Test-Path (Join-Path $jdkBin 'java.exe')) -or !(Test-Path (Join-Path $mavenBin 'mvn.cmd'))) {
    throw 'Java 21 or Maven was not found at the expected G: drive path.'
}
$identity = [Security.Principal.WindowsIdentity]::GetCurrent()
$principal = [Security.Principal.WindowsPrincipal]::new($identity)
if (!$principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    throw 'Open PowerShell with Run as administrator, then run this script again.'
}
$machinePath = [Environment]::GetEnvironmentVariable('Path', 'Machine')
$remaining = @($machinePath -split ';' | Where-Object {
    $_ -and $_.TrimEnd('\') -ine $jdkBin.TrimEnd('\') -and $_.TrimEnd('\') -ine $mavenBin.TrimEnd('\')
})
[Environment]::SetEnvironmentVariable('JAVA_HOME', $jdk, 'Machine')
[Environment]::SetEnvironmentVariable('MAVEN_HOME', $maven, 'Machine')
[Environment]::SetEnvironmentVariable('Path', (@($jdkBin, $mavenBin) + $remaining -join ';'), 'Machine')
Write-Host 'System-wide Java 21 and Maven paths are set. Open a new terminal to use them.'
