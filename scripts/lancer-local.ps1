
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
Get-Command mvn, java -ErrorAction Stop | Out-Null
if (-not $env:ADMIN_PASSWORD) {
    $secret = Read-Host "Mot de passe administrateur (10 caractères minimum)" -AsSecureString
    $env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $secret).Password
}
$env:EUREKA_INSTANCE_IP_ADDRESS = "127.0.0.1"
mvn clean package
if ($LASTEXITCODE -ne 0) { throw "Compilation Maven en échec." }
$children = @()
try {
    foreach ($module in @("annuaire", "identite", "repertoire", "collecte", "passerelle")) {
        $jar = "$module/target/$module-1.0.0.jar"
        $children += Start-Process -FilePath java -ArgumentList "-Xmx256m","-XX:ActiveProcessorCount=2","-jar",$jar,"--server.address=127.0.0.1" -PassThru -NoNewWindow
    }
    Write-Host "Application : http://localhost:8080. Ctrl+C pour arrêter."
    while ($true) {
        Start-Sleep -Seconds 3
        foreach ($process in $children) {
            if ($process.HasExited) { throw "Un service a quitté le processus. Consulter les messages ci-dessus." }
        }
    }
} finally {
    foreach ($process in $children) { if (-not $process.HasExited) { Stop-Process -Id $process.Id } }
}
