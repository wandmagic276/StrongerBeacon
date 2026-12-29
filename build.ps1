[CmdletBinding()]
param(
    [string]$JdkBin = '',
    [string]$LibrariesDirectory = '',
    [string]$OutputDirectory = ''
)

$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$modVersion = '1.0.2'
$neoforgeVersion = '26.4.1.7-beta'
$minecraftVersion = '26.4.1.7-beta'

if (-not $JdkBin) {
    $JdkBin = Join-Path $env:APPDATA '.minecraft\runtime\java-runtime-epsilon\bin'
}
if (-not $LibrariesDirectory) {
    $LibrariesDirectory = [System.IO.Path]::GetFullPath((Join-Path $projectRoot '..\..\..\libraries'))
}

$javac = Join-Path $JdkBin 'javac.exe'
$jarTool = Join-Path $JdkBin 'jar.exe'
if (-not (Test-Path -LiteralPath $javac)) { throw "javac not found: $javac" }
if (-not (Test-Path -LiteralPath $jarTool)) { throw "jar tool not found: $jarTool" }
if (-not (Test-Path -LiteralPath $LibrariesDirectory)) { throw "Libraries directory not found: $LibrariesDirectory" }

if (-not $OutputDirectory) {
    $OutputDirectory = Join-Path $projectRoot 'dist'
}

$neoforgeJar = Join-Path $LibrariesDirectory "net\neoforged\neoforge\$neoforgeVersion\neoforge-$neoforgeVersion-universal.jar"
$minecraftJar = Join-Path $LibrariesDirectory "net\neoforged\minecraft-client-patched\$minecraftVersion\minecraft-client-patched-$minecraftVersion.jar"
if (-not (Test-Path -LiteralPath $neoforgeJar)) { throw "NeoForge jar not found: $neoforgeJar" }
if (-not (Test-Path -LiteralPath $minecraftJar)) { throw "Minecraft patched jar not found: $minecraftJar" }

$mixinJar = Get-ChildItem -LiteralPath $LibrariesDirectory -Recurse -File -Filter 'sponge-mixin-*.jar' |
    Select-Object -First 1 -ExpandProperty FullName
if (-not $mixinJar) { throw "Sponge Mixin jar not found under $LibrariesDirectory" }

$dependencyJars = Get-ChildItem -LiteralPath $LibrariesDirectory -Recurse -File -Filter '*.jar' |
    Where-Object {
        $_.FullName -notmatch '(?i)\\net\\neoforged\\(neoforge|minecraft-client-patched)\\' -and
        $_.FullName -notmatch '(?i)\\net\\fabricmc\\sponge-mixin\\'
    } |
    Select-Object -ExpandProperty FullName

$compileClasspath = @($neoforgeJar, $minecraftJar, $mixinJar) + $dependencyJars
$classpath = $compileClasspath -join ';'

$buildDirectory = Join-Path $projectRoot 'build'
$classesDirectory = Join-Path $buildDirectory 'classes'
if (Test-Path -LiteralPath $classesDirectory) {
    Remove-Item -LiteralPath $classesDirectory -Recurse -Force
}
New-Item -ItemType Directory -Path $classesDirectory -Force | Out-Null

$sources = Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src\main\java') -Recurse -File -Filter '*.java' |
    Select-Object -ExpandProperty FullName
$javacArguments = @(
    '--release', '25',
    '-encoding', 'UTF-8',
    '-parameters',
    '-proc:none',
    '-Xlint:all,-classfile',
    '-classpath', $classpath,
    '-d', $classesDirectory
) + $sources

Write-Output "Compiling $($sources.Count) source file(s) against NeoForge $neoforgeVersion..."
& $javac @javacArguments
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }

$resourcesDirectory = Join-Path $projectRoot 'src\main\resources'
Copy-Item -Path (Join-Path $resourcesDirectory '*') -Destination $classesDirectory -Recurse -Force

New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
$jarPath = Join-Path $OutputDirectory "strongerbeacon-neoforge-26.4.1-$modVersion.jar"
if (Test-Path -LiteralPath $jarPath) {
    Remove-Item -LiteralPath $jarPath -Force
}
& $jarTool --create --file $jarPath -C $classesDirectory .
if ($LASTEXITCODE -ne 0) { throw "jar tool failed with exit code $LASTEXITCODE" }

$hash = (Get-FileHash -LiteralPath $jarPath -Algorithm SHA256).Hash
Write-Output "Built: $jarPath"
Write-Output "SHA-256: $hash"
