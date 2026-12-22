# 离线编译脚本：用 javac 直接编出 classes，不依赖 Gradle。
# 用法（在仓库根目录）：
#   $env:JAVA_HOME    = 'C:\path\to\jdk-21'
#   $env:MC_NAMED_JAR = 'C:\path\to\mc-1.21.1-named.jar'      # remap 成 named/mojmap 的原版 jar
#   $env:NEOFORGE_JAR = 'C:\path\to\neoforge-21.1.268-universal.jar'
#   $env:LIBRARIES    = 'C:\path\to\.minecraft\libraries'
#   .\build.ps1
#
# 说明：Windows 命令行有长度限制，所以文件列表写进 args.txt 再传给 javac。
#       classpath 必须去重，否则 securejarhandler 会报 Duplicate key。
$ErrorActionPreference = 'Stop'

$root = $PSScriptRoot
$out  = Join-Path $root 'out'
Remove-Item $out -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path $out -Force | Out-Null

if (-not $env:JAVA_HOME)       { throw '请先设置 JAVA_HOME 指向 JDK 21' }
if (-not $env:MC_NAMED_JAR)    { throw '请先设置 MC_NAMED_JAR（remap 成 named 的原版 jar）' }
if (-not $env:NEOFORGE_JAR)    { throw '请先设置 NEOFORGE_JAR' }
if (-not $env:LIBRARIES)       { throw '请先设置 LIBRARIES（.minecraft/libraries）' }

$javac = Join-Path $env:JAVA_HOME 'bin\javac.exe'
if (-not (Test-Path $javac)) { throw "找不到 javac: $javac" }

# NeoForge 的补丁 jar 必须排在前面：有些符号（如 BlockEntityType.BlockEntitySupplier）
# 只有在 NeoForge 打过补丁的 class 里才是 public。
$cp = @()
$cp += $env:NEOFORGE_JAR.Replace('\', '/')
$cp += $env:MC_NAMED_JAR.Replace('\', '/')
$cp += Get-ChildItem $env:LIBRARIES -Recurse -Filter '*.jar' -ErrorAction SilentlyContinue |
       ForEach-Object { $_.FullName.Replace('\', '/') }
$cp = $cp | Select-Object -Unique

$files = Get-ChildItem (Join-Path $root 'src\main\java') -Recurse -Filter '*.java' |
         ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }

$lines = @('-encoding', 'UTF-8', '-nowarn', '-proc:none',
           '-cp', ('"' + ($cp -join ';') + '"'),
           '-d', ('"' + $out.Replace('\', '/') + '"'))
$lines += $files
$argFile = Join-Path $root 'args.txt'
[IO.File]::WriteAllLines($argFile, $lines, (New-Object Text.UTF8Encoding($false)))

& $javac '-J-Duser.language=en' '-J-Duser.country=US' "@$argFile" 2>&1 | Tee-Object -FilePath (Join-Path $root 'build.log')

$count = (Get-ChildItem $out -Recurse -Filter '*.class' -ErrorAction SilentlyContinue).Count
Write-Host "class 文件: $count"
if ($count -eq 0) { throw '编译失败：out 目录里没有 .class' }
