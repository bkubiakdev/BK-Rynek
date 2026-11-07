param([switch]$Offline)
$ErrorActionPreference = 'Stop'
$repo = Split-Path $PSScriptRoot -Parent
$versions = @('1.21.1','1.21.3','1.21.4','1.21.5','1.21.6','1.21.8','1.21.10')
$release = Join-Path $repo 'dist/all-versions'
New-Item -ItemType Directory -Force $release | Out-Null
foreach ($version in $versions) {
    $project = if ($version -eq '1.21.4') { $repo } else { Join-Path $repo "ports/$version" }
    $arguments = @('-p', $project, 'build', '-x', 'test')
    if ($Offline) { $arguments = @('--offline') + $arguments }
    & (Join-Path $repo 'gradlew.bat') @arguments
    if ($LASTEXITCODE -ne 0) { throw "Build failed: $version" }
    $gradleText=Get-Content -LiteralPath (Join-Path $project 'build.gradle') -Raw
    $versionMatch=[regex]::Match($gradleText,"(?m)^version='([^']+)'")
    if(!$versionMatch.Success){throw "Cannot resolve artifact version: $project"}
    $artifactVersion=$versionMatch.Groups[1].Value
    $artifact = Join-Path $project "build/libs/BK-Rynek-$artifactVersion-$version-$artifactVersion.jar"
    Copy-Item -LiteralPath $artifact -Destination (Join-Path $release "BK-Rynek-$artifactVersion-$version.jar")
}
$hashes = Get-ChildItem -LiteralPath $release -Filter '*.jar' | Sort-Object Name | ForEach-Object {
    '{0}  {1}' -f (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant(), $_.Name
}
[IO.File]::WriteAllLines((Join-Path $release 'SHA256SUMS.txt'), [string[]]$hashes)
Write-Output "Ready: $release"
