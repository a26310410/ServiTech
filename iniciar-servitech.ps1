param([string]$Java = 'java')

$ErrorActionPreference = 'Stop'
$jar = Join-Path $PSScriptRoot 'target\ServiTechTaller-jar-with-dependencies.jar'
if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) {
    throw 'Primero genera el JAR con mvn package.'
}

# Maven puede reemplazar el JAR de target mientras la aplicación sigue abierta.
$copia = Join-Path ([System.IO.Path]::GetTempPath()) ("ServiTech-{0}.jar" -f [guid]::NewGuid())
try {
    Copy-Item -LiteralPath $jar -Destination $copia
    $proceso = Start-Process -FilePath $Java -ArgumentList @('-jar', ('"{0}"' -f $copia)) -PassThru -Wait
    exit $proceso.ExitCode
} finally {
    Remove-Item -LiteralPath $copia -ErrorAction SilentlyContinue
}
