# Downloads the latest pipeline reports from GitHub and imports them into DefectDojo.
# Prerequisites: GitHub CLI (gh auth login), DefectDojo running on http://localhost:8080
# Usage (PowerShell):
#   $env:DD_TOKEN = "<your DefectDojo API v2 key>"
#   .\security\defectdojo\import-reports.ps1 -Product "SecureTasks" -Engagement "CI"
param(
    [string]$DojoUrl    = "http://localhost:8080",
    [string]$Product    = "SecureTasks",
    [string]$Engagement = "CI"
)

if (-not $env:DD_TOKEN) { throw "Set `$env:DD_TOKEN first (DefectDojo > user menu > API v2 Key)." }

$dir = "reports"
Remove-Item -Recurse -Force $dir -ErrorAction SilentlyContinue
gh run download --dir $dir   # downloads all artifacts of the latest run

function Import-Report($file, $scanType) {
    if (-not (Test-Path $file)) { Write-Host "Skipping $file (not found)"; return }
    Write-Host "Importing $file as '$scanType'"
    curl.exe -s -X POST "$DojoUrl/api/v2/import-scan/" `
        -H "Authorization: Token $env:DD_TOKEN" `
        -F "scan_type=$scanType" `
        -F "file=@$file" `
        -F "product_name=$Product" `
        -F "engagement_name=$Engagement" `
        -F "auto_create_context=true" `
        -F "active=true" -F "verified=false" | Out-Null
}

Import-Report "$dir/trivy-report/trivy-report.json"        "Trivy Scan"
Import-Report "$dir/trivy-fs-report/trivy-fs-report.json"  "Trivy Scan"
Import-Report "$dir/gitleaks-report/results.sarif"         "SARIF"
Import-Report "$dir/zap-report/report_json.json"           "ZAP Scan"
Write-Host "Done. Open DefectDojo > Products > $Product"
