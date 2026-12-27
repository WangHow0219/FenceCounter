param([Parameter(Mandatory)][string]$Jdk, [switch]$Install)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$app = Join-Path (Split-Path $PSScriptRoot) 'ModrinthApp'
$meta = Join-Path $app 'meta'
$mods = Join-Path $app 'profiles/How_s Vanilla+ (1)/mods'
$build = Join-Path $PSScriptRoot 'build'
$stage = Join-Path $build ([Guid]::NewGuid().ToString('N'))
$classes = Join-Path $stage 'classes'
$tests = Join-Path $stage 'tests'
$deps = Join-Path $stage 'deps'
New-Item -ItemType Directory -Path $classes,$tests,$deps -Force | Out-Null

function Invoke-Jdk([string]$Tool, [string[]]$Arguments) {
    & (Join-Path $Jdk "bin/$Tool.exe") @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Tool failed (exit $LASTEXITCODE)" }
}

function Quote-Arg([string]$Value) { '"' + $Value.Replace('\','/') + '"' }

try {
    $cloth = Join-Path $mods 'cloth-config-fabric-26.3.172.jar'
    foreach ($dependency in @((Join-Path $mods 'fabric-api-0.170.0+26.3.jar'), $cloth)) {
        $zip = [IO.Compression.ZipFile]::OpenRead($dependency)
        try {
            foreach ($entry in $zip.Entries | Where-Object { $_.FullName -like 'META-INF/jars/*.jar' }) {
                [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, (Join-Path $deps $entry.Name), $true)
            }
        } finally { $zip.Dispose() }
    }

    $classpath = @((Join-Path $meta 'versions/26.3-0.20.1/26.3-0.20.1.jar'),
        (Join-Path $mods 'modmenu-21.0.3.jar'), $cloth)
    $classpath += @(Get-ChildItem $deps -Filter '*.jar' | Select-Object -ExpandProperty FullName)
    $classpath += @(Get-ChildItem (Join-Path $meta 'libraries') -Recurse -Filter '*.jar' |
        Where-Object Name -Match '^(fabric-loader-0\.20\.1|joml-|gson-|slf4j-api-|datafixerupper-|brigadier-|guava-|fastutil-)' |
        Select-Object -ExpandProperty FullName)
    $compile = @('-proc:none','--release','25','-d',(Quote-Arg $classes),'-classpath',(Quote-Arg ($classpath -join ';')))
    $compile += @(Get-ChildItem (Join-Path $PSScriptRoot 'src/main/java') -Recurse -Filter '*.java' | ForEach-Object { Quote-Arg $_.FullName })
    $argFile = Join-Path $stage 'compile.args'
    [IO.File]::WriteAllLines($argFile, $compile, [Text.UTF8Encoding]::new($false))
    Invoke-Jdk 'javac' @("@$argFile")

    $testFiles = @(Get-ChildItem (Join-Path $PSScriptRoot 'src/test/java') -Recurse -Filter '*.java' | Select-Object -ExpandProperty FullName)
    Invoke-Jdk 'javac' (@('-proc:none','-classpath',$classes,'-d',$tests) + $testFiles)
    Invoke-Jdk 'java' @('-cp',"$classes;$tests",'local.fencecounter.EnclosureTest')
    Invoke-Jdk 'java' @('-Djava.awt.headless=true','-cp',"$classes;$tests",'local.fencecounter.PortraitPixelsTest',$classpath[0],(Join-Path $build 'portraits.png'))

    $resources = Join-Path $PSScriptRoot 'src/main/resources'
    $jar = Join-Path $build 'fencecounter-0.1.0+26.3.jar'
    Invoke-Jdk 'jar' @('--create','--file',$jar,'-C',$classes,'.','-C',$resources,'.')
    Write-Output $jar
    if ($Install) {
        $target = Join-Path $mods (Split-Path $jar -Leaf)
        Copy-Item -LiteralPath $jar -Destination $target -ErrorAction Stop
        Write-Output "Installed: $target"
    }
} finally {
    Remove-Item -LiteralPath $stage -Recurse -Force
}