[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$jdkBin = Join-Path $env:APPDATA '.minecraft\runtime\java-runtime-epsilon\bin'
$librariesDirectory = [System.IO.Path]::GetFullPath((Join-Path $projectRoot '..\..\..\libraries'))
$neoforgeVersion = '26.4.1.7-beta'
$minecraftVersion = '26.4.1.7-beta'
$javac = Join-Path $jdkBin 'javac.exe'
$jarTool = Join-Path $jdkBin 'jar.exe'

$modJar = Join-Path $projectRoot 'dist\strongerbeacon-neoforge-26.4.1-1.0.1.jar'
if (-not (Test-Path -LiteralPath $modJar)) {
    throw "Build the main mod first: $modJar"
}

$neoforgeJar = Join-Path $librariesDirectory "net\neoforged\neoforge\$neoforgeVersion\neoforge-$neoforgeVersion-universal.jar"
$minecraftJar = Join-Path $librariesDirectory "net\neoforged\minecraft-client-patched\$minecraftVersion\minecraft-client-patched-$minecraftVersion.jar"
$mixinJar = Get-ChildItem -LiteralPath $librariesDirectory -Recurse -File -Filter 'sponge-mixin-*.jar' |
    Select-Object -First 1 -ExpandProperty FullName
$dependencyJars = Get-ChildItem -LiteralPath $librariesDirectory -Recurse -File -Filter '*.jar' |
    Where-Object {
        $_.FullName -notmatch '(?i)\\net\\neoforged\\(neoforge|minecraft-client-patched)\\' -and
        $_.FullName -notmatch '(?i)\\net\\fabricmc\\sponge-mixin\\'
    } |
    Select-Object -ExpandProperty FullName
$classpath = (@($modJar, $neoforgeJar, $minecraftJar, $mixinJar) + $dependencyJars) -join ';'

$classesDirectory = Join-Path $projectRoot 'qa-build\classes'
if (Test-Path -LiteralPath $classesDirectory) {
    Remove-Item -LiteralPath $classesDirectory -Recurse -Force
}
New-Item -ItemType Directory -Path $classesDirectory -Force | Out-Null

$sources = Get-ChildItem -LiteralPath (Join-Path $projectRoot 'qa-src\java') -Recurse -File -Filter '*.java' |
    Select-Object -ExpandProperty FullName
& $javac '--release', '25', '-encoding', 'UTF-8', '-parameters', '-proc:none',
    '-Xlint:all,-classfile', '-classpath', $classpath, '-d', $classesDirectory @sources
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }

Copy-Item -Path (Join-Path $projectRoot 'qa-src\resources\*') -Destination $classesDirectory -Recurse -Force
$qaJar = Join-Path $projectRoot 'qa-build\strongerbeacon_qa-1.0.1.jar'
if (Test-Path -LiteralPath $qaJar) {
    Remove-Item -LiteralPath $qaJar -Force
}
& $jarTool --create --file $qaJar -C $classesDirectory .
if ($LASTEXITCODE -ne 0) { throw "jar failed with exit code $LASTEXITCODE" }
Write-Output "Built QA mod: $qaJar"
