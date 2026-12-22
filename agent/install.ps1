<#
Installs the agent on this computer and runs it at startup, then every 4 hours.
Run as administrator:
  .\install.ps1 -ServerUrl https://helpdesk.example.com
  .\install.ps1 -Uninstall
#>
#Requires -RunAsAdministrator
param([string]$ServerUrl, [switch]$Uninstall)

$ErrorActionPreference = 'Stop'
$name = 'Help Desk IT Agent'
$folder = Join-Path $env:ProgramFiles 'HelpDeskAgent'

if ($Uninstall) {
    Unregister-ScheduledTask -TaskName $name -Confirm:$false -ErrorAction SilentlyContinue
    if (Test-Path $folder) { Remove-Item $folder -Recurse -Force }
    Write-Host 'Agent removed.'
    return
}

if (-not $ServerUrl) { $ServerUrl = Read-Host 'Server address (for example https://helpdesk.example.com)' }
$secure = Read-Host 'Agent key (AGENT_KEY on the server)' -AsSecureString
$key = [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))

$exe = Join-Path $PSScriptRoot 'bin\HelpDeskAgent.exe'
if (-not (Test-Path $exe)) { throw 'Run build.cmd first.' }
New-Item -ItemType Directory -Force $folder | Out-Null
Copy-Item $exe $folder -Force

# The key is readable by administrators and the system only: permissions first, content second.
$config = Join-Path $folder 'HelpDeskAgent.exe.config'
New-Item -ItemType File -Force $config | Out-Null
& icacls.exe $config /inheritance:r /grant '*S-1-5-18:F' '*S-1-5-32-544:F' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Could not protect the configuration file.' }
[xml]$xml = Get-Content "$exe.config" -Raw
$xml.SelectSingleNode("//add[@key='ServerUrl']").value = $ServerUrl
$xml.SelectSingleNode("//add[@key='AgentKey']").value = $key
$xml.Save($config)

$target = Join-Path $folder 'HelpDeskAgent.exe'
$startup = New-ScheduledTaskTrigger -AtStartup
$startup.Delay = 'PT2M'
$repeat = New-ScheduledTaskTrigger -Once -At (Get-Date) -RepetitionInterval (New-TimeSpan -Hours 4) -RandomDelay (New-TimeSpan -Minutes 10)
$settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit (New-TimeSpan -Minutes 10)
Register-ScheduledTask -TaskName $name -Action (New-ScheduledTaskAction -Execute $target) -Trigger $startup, $repeat `
    -Settings $settings -User 'S-1-5-18' -RunLevel Highest -Force | Out-Null

& $target
if ($LASTEXITCODE -ne 0) { throw "The agent is installed, but its first report failed. See $folder\agent.log" }
Write-Host 'Agent installed.'
