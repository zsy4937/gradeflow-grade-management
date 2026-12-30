[CmdletBinding()]
param(
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'
try {
    [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
    $OutputEncoding = New-Object System.Text.UTF8Encoding($false)
} catch {
    # Older terminals may not expose a console handle; Docker output remains readable.
}

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$composeFile = Join-Path $projectRoot 'docker-compose.yml'
$webUrl = 'http://localhost'
Set-Location -LiteralPath $projectRoot

function Test-DockerEngine {
    try {
        $null = & docker info --format '{{.ServerVersion}}' 2>$null
        if ($LASTEXITCODE -eq 0) { return $true }
    } catch {
        # Docker Desktop may still be starting.
    }
    return $false
}

Write-Host '============================================================' -ForegroundColor DarkCyan
Write-Host '  大学生成绩管理系统 - 从 IntelliJ IDEA 启动 Docker 版' -ForegroundColor Cyan
Write-Host '============================================================' -ForegroundColor DarkCyan
Write-Host "项目目录: $projectRoot"

if (-not (Test-Path -LiteralPath $composeFile -PathType Leaf)) {
    throw "找不到 Compose 文件: $composeFile"
}
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw '未找到 docker 命令。请确认已安装 Docker Desktop 并重新打开 IDEA。'
}

# Docker Desktop 是 IDE 运行时的外部依赖。即使它尚未启动，也从 IDEA 的一键运行中拉起。
$engineReady = Test-DockerEngine
if (-not $engineReady) {
    $desktop = Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'
    Write-Host '[1/4] Docker Engine 未就绪，正在启动 Docker Desktop（首次可能需要几十秒）...' -ForegroundColor Yellow
    # 新版 Docker Desktop 自带 CLI，可同时处理“界面没开”和“界面开了但引擎已停止”两种情况。
    $previousPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & docker desktop start 2>&1 | ForEach-Object { Write-Host $_ }
    $cliExit = $LASTEXITCODE
    $ErrorActionPreference = $previousPreference
    if ($cliExit -ne 0) {
        # 兼容不支持 `docker desktop start` 的旧版本。
        $desktopProcess = Get-Process -Name 'Docker Desktop' -ErrorAction SilentlyContinue
        if (-not $desktopProcess) {
            if (-not (Test-Path -LiteralPath $desktop -PathType Leaf)) {
                throw "Docker Engine 未运行，且找不到 Docker Desktop: $desktop"
            }
            Start-Process -FilePath $desktop | Out-Null
        }
    }

    $deadline = (Get-Date).AddSeconds(180)
    do {
        Start-Sleep -Seconds 2
        $engineReady = Test-DockerEngine
    } until ($engineReady -or (Get-Date) -ge $deadline)
    if (-not $engineReady) {
        throw '等待 Docker Engine 超时。请打开 Docker Desktop，确认左下角显示 Engine running 后重新运行本配置。'
    }
}
$dockerVersion = (& docker version --format '{{.Server.Version}}' 2>$null | Select-Object -First 1)
Write-Host "[1/4] Docker Engine 已就绪，Server $dockerVersion" -ForegroundColor Green

Write-Host '[2/4] 正在构建并启动大学生成绩管理系统三容器（MySQL 8.4 / Spring Boot / Nginx+Vue）...' -ForegroundColor Yellow
$ErrorActionPreference = 'Continue'
& docker compose --project-directory $projectRoot -f $composeFile up -d --build --remove-orphans
$composeExit = $LASTEXITCODE
$ErrorActionPreference = 'Stop'
if ($composeExit -ne 0) {
    throw "docker compose up 失败（退出码 $composeExit）。请查看上方构建日志，或运行 docker compose logs。"
}

Write-Host '[3/4] 等待 Web 入口、数据库与后端健康检查通过（首次启动需初始化 MySQL）...' -ForegroundColor Yellow
$deadline = (Get-Date).AddSeconds(180)
$apiReady = $false
$lastState = ''
do {
    Start-Sleep -Seconds 2
    try {
        $web = Invoke-WebRequest -Uri "$webUrl/healthz" -UseBasicParsing -TimeoutSec 3
        $api = Invoke-WebRequest -Uri "$webUrl/api/public/registration-options" -UseBasicParsing -TimeoutSec 3
        if ($web.StatusCode -eq 200 -and $api.StatusCode -eq 200) {
            $payload = $api.Content | ConvertFrom-Json
            if ($payload.code -eq 0) { $apiReady = $true }
        }
    } catch {
        $lastState = $_.Exception.Message
    }
} until ($apiReady -or (Get-Date) -ge $deadline)

if (-not $apiReady) {
    Write-Host '最近的启动日志：' -ForegroundColor Yellow
    $ErrorActionPreference = 'Continue'
    & docker compose --project-directory $projectRoot -f $composeFile ps
    & docker compose --project-directory $projectRoot -f $composeFile logs --tail 60
    $ErrorActionPreference = 'Stop'
    throw "应用在 180 秒内未就绪（$webUrl）。最近错误: $lastState"
}

Write-Host '[4/4] 服务健康，容器状态：' -ForegroundColor Green
$ErrorActionPreference = 'Continue'
& docker compose --project-directory $projectRoot -f $composeFile ps
$ErrorActionPreference = 'Stop'

Write-Host ''
Write-Host '============================================================' -ForegroundColor Green
Write-Host '  启动成功！请使用浏览器访问: http://localhost' -ForegroundColor Green
Write-Host '  管理员 admin / Admin@123456' -ForegroundColor Green
Write-Host '  教师 T1001 / Teacher@123456；学生 2023010101 / Student@123456' -ForegroundColor Green
Write-Host '  数据库和图片等数据保存在 Docker 卷 gradeflow_gradeflow_mysql_data。' -ForegroundColor DarkGray
Write-Host '============================================================' -ForegroundColor Green

if (-not $NoBrowser) {
    try {
        Start-Process $webUrl | Out-Null
        Write-Host '已尝试自动打开默认浏览器。' -ForegroundColor Gray
    } catch {
        Write-Host "浏览器未能自动打开，请手动访问 $webUrl" -ForegroundColor Yellow
    }
}
