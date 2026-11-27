#requires -version 5.1
<#
    Xiao_Bai_coding build script (zero third-party dependencies; JDK only).

    Usage:
        .\build.ps1            compile + package
        .\build.ps1 -Clean     clean before compiling
        .\build.ps1 -Test      compile, then run the self check
        .\build.ps1 -Run       compile, then start the IDE

    Notes:
      1) If script execution is blocked, use build.bat instead, or run
         powershell -ExecutionPolicy Bypass -File build.ps1
      2) Source paths may contain non-ASCII characters. Instead of an absolute
         path list, we switch to the project root and use relative paths so the
         javac argument file stays pure ASCII.
#>
param(
    [switch]$Clean,
    [switch]$Test,
    [switch]$Run,
    [string]$JavaHome = $env:JAVA_HOME
)

$ErrorActionPreference = 'Continue'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$root = Split-Path -Parent $MyInvocation.MyCommand.Definition
Push-Location $root
try {
    function Resolve-Jdk([string]$hint) {
        $candidates = @()
        if ($hint) { $candidates += $hint }
        $jc = Get-Command javac -ErrorAction SilentlyContinue
        if ($jc) { $candidates += (Split-Path -Parent $jc.Source) }
        $candidates += @('D:\Java\jdk-25', 'D:\Java\jdk-21', 'D:\Java\jdk-17',
                         'C:\Program Files\Java\jdk1.8.0_513', 'C:\Program Files\Java\jdk-17',
                         'C:\Program Files\Java\jdk1.8.0_202')
        foreach ($c in $candidates) {
            if ($c -and (Test-Path (Join-Path $c 'bin\javac.exe'))) { return (Resolve-Path $c).Path }
        }
        throw 'JDK not found. Install JDK 8+ or set JAVA_HOME.'
    }

    $jdk = Resolve-Jdk $JavaHome
    $javac = Join-Path $jdk 'bin\javac.exe'
    $java = Join-Path $jdk 'bin\java.exe'
    $jarExe = Join-Path $jdk 'bin\jar.exe'
    Write-Host "[build] JDK   : $jdk"

    if ($Clean -and (Test-Path 'build')) {
        Remove-Item -Recurse -Force 'build'
    }
    New-Item -ItemType Directory -Force -Path 'build\classes', 'build\test-classes', 'build\dist' | Out-Null

    # ---- pick a supported --release ----
    $release = $null
    $probeDir = Join-Path $env:TEMP ("xb_probe_" + [guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Force -Path $probeDir | Out-Null
    Set-Content -Path (Join-Path $probeDir 'P.java') -Value 'public class P { }' -Encoding ascii
    foreach ($r in @('8', '11', '17')) {
        & $javac --release $r -d $probeDir (Join-Path $probeDir 'P.java') 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) { $release = $r; break }
    }
    Remove-Item -Recurse -Force $probeDir -ErrorAction SilentlyContinue
    if ($release) { Write-Host "[build] target: Java $release" } else { Write-Host '[build] target: javac default' }

    # ---- compile main sources ----
    $sources = @(Get-ChildItem -Path 'src\main\java' -Recurse -Filter *.java |
        ForEach-Object { $_.FullName.Substring($root.Length + 1) })
    if ($sources.Count -eq 0) { throw 'No sources found under src\main\java' }
    Write-Host "[build] sources: $($sources.Count)"

    $argFile = 'build\sources.txt'
    $sources | Set-Content -Path $argFile -Encoding ascii
    $argRef = '@' + $argFile
    Write-Host "[build] argfile: $argRef"
    $javacArgs = @('-encoding', 'UTF-8', '-g', '-nowarn')
    if ($release) { $javacArgs += @('--release', $release, '-Xlint:-options') }
    $javacArgs += @('-d', 'build\classes', $argRef)

    Write-Host '[build] compiling ...'
    & $javac @javacArgs
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }

    if (Test-Path 'src\main\resources') {
        Copy-Item -Path 'src\main\resources\*' -Destination 'build\classes' -Recurse -Force
        Write-Host '[build] resources copied'
    }

    # ---- compile self check ----
    if (Test-Path 'src\test\java') {
        $testSources = @(Get-ChildItem -Path 'src\test\java' -Recurse -Filter *.java |
            ForEach-Object { $_.FullName.Substring($root.Length + 1) })
        if ($testSources.Count -gt 0) {
            $testArgFile = 'build\test-sources.txt'
            $testSources | Set-Content -Path $testArgFile -Encoding ascii
            $testArgs = @('-encoding', 'UTF-8', '-g', '-nowarn')
            if ($release) { $testArgs += @('--release', $release, '-Xlint:-options') }
            $testArgRef = '@' + $testArgFile
            $testArgs += @('-cp', 'build\classes', '-d', 'build\test-classes', $testArgRef)
            Write-Host '[build] compiling self check ...'
            & $javac @testArgs
            if ($LASTEXITCODE -ne 0) { throw 'Self check compilation failed.' }
        }
    }

    # ---- package ----
    $jar = 'build\dist\XiaoBaiCoding.jar'
    Write-Host '[build] packaging jar ...'
    & $jarExe cfe $jar com.xiaobai.ide.app.Main -C 'build\classes' .
    if ($LASTEXITCODE -ne 0) { throw 'Packaging failed.' }
    Write-Host "[build] done -> $jar"

    if ($Test) {
        Write-Host '[test] running self check ...'
        & $java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' `
            -cp 'build\classes;build\test-classes' com.xiaobai.ide.selfcheck.SelfCheck
        if ($LASTEXITCODE -ne 0) { throw 'Self check failed.' }
    }

    if ($Run) {
        Write-Host '[run] starting Xiao_Bai_coding ...'
        & $java '-Dfile.encoding=UTF-8' -jar $jar
    }
}
finally {
    Pop-Location
}