[CmdletBinding()]
param(
    [ValidatePattern('^[a-zA-Z0-9-]+$')]
    [string]$Codespace = 'silver-space-waddle-774px9rwpg96hp6r'
)

$ErrorActionPreference = 'Stop'

$gh = Get-Command gh.exe -CommandType Application
$orca = Get-Process -Name Orca -ErrorAction SilentlyContinue |
    Where-Object { $_.MainWindowHandle -ne [IntPtr]::Zero } |
    Select-Object -First 1

if (-not $orca) {
    throw 'Open the Orca desktop app before running this script.'
}

$forwarder = Start-Process -FilePath $gh.Source `
    -ArgumentList @('codespace', 'ports', 'forward', '6768:16768', '-c', $Codespace) `
    -NoNewWindow -PassThru

try {
    Write-Host 'Keep this PowerShell window open. Quit Orca to stop port forwarding.'
    while (-not $orca.HasExited -and -not $forwarder.HasExited) {
        Start-Sleep -Seconds 1
    }

    if ($forwarder.HasExited -and $forwarder.ExitCode -ne 0) {
        throw "GitHub CLI exited with code $($forwarder.ExitCode). See its message above."
    }
}
finally {
    if (-not $forwarder.HasExited) {
        Stop-Process -InputObject $forwarder -ErrorAction SilentlyContinue
        Write-Host 'Orca port forwarding stopped.'
    }
}
