# Claude Code 快捷启动脚本
# 使用方法: 在外部 PowerShell 终端运行 .\claude-start.ps1

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Claude Code - DeepSeek V4 Pro" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "模型: deepseek-v4-pro (1.6T 参数)" -ForegroundColor Green
Write-Host "API: https://api.deepseek.com/anthropic" -ForegroundColor Green
Write-Host ""
Write-Host "正在启动 Claude Code..." -ForegroundColor Yellow
Write-Host ""

# 设置环境变量（当前会话）
$env:ANTHROPIC_BASE_URL = "https://api.deepseek.com/anthropic"
$env:ANTHROPIC_AUTH_TOKEN = "[REDACTED-API-TOKEN]"
$env:API_TIMEOUT_MS = "600000"
$env:ANTHROPIC_MODEL = "deepseek-v4-pro"
$env:ANTHROPIC_SMALL_FAST_MODEL = "deepseek-v4-pro"
$env:CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC = "1"

# 查找 claude 命令
$claudeCmd = Get-Command claude -ErrorAction SilentlyContinue

if ($claudeCmd) {
    # 使用找到的 claude 命令
    & claude @args
} else {
    # 尝试直接使用 node 运行
    $claudePath = "D:\node\node_global\node_modules\@anthropic-ai\claude-code\bin\claude.js"
    if (Test-Path $claudePath) {
        & "D:\node\node.exe" $claudePath @args
    } else {
        Write-Host "错误: 找不到 Claude Code 安装" -ForegroundColor Red
        Write-Host "请在外部终端运行: npm install -g @anthropic-ai/claude-code" -ForegroundColor Yellow
    }
}
