# ESMS Report Compiler
# Uses headless Google Chrome to compile report.html into ESMS_Project_Report.pdf

$chromePath = "C:\Program Files\Google\Chrome\Application\chrome.exe"
$htmlPath = "c:\Users\User\Desktop\supermarket\report.html"
$pdfPath = "c:\Users\User\Desktop\supermarket\ESMS_Project_Report.pdf"

Write-Host "Checking if Google Chrome exists at $chromePath..."
if (Test-Path $chromePath) {
    Write-Host "Found Google Chrome. Initiating PDF generation..."
    
    # Run Chrome in headless mode to render and print the HTML to PDF
    & $chromePath --headless --disable-gpu --print-to-pdf=$pdfPath $htmlPath
    
    Start-Sleep -Seconds 2
    
    if (Test-Path $pdfPath) {
        $fileSize = (Get-Item $pdfPath).Length
        Write-Host "PDF report successfully compiled at: $pdfPath ($fileSize bytes)"
    } else {
        Write-Error "PDF compilation finished but file was not found!"
    }
} else {
    Write-Error "Google Chrome was not found at $chromePath. Please ensure Chrome is installed."
}
