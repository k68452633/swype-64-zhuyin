# Windows build for Swype 64 (test signing unless -Ks/-PassFile given)
# Mirrors build.sh: aapt2 -> javac(Java 8) -> d8 -> zip dex -> restore icons -> zipalign -> apksigner
param(
  [string]$Sdk = "$env:LOCALAPPDATA\Android\Sdk",
  [string]$BuildTools = "36.0.0",
  [string]$Platform = "android-36",
  [string]$Ks = "",
  [string]$PassFile = "",
  [string]$Out = "Swype-64-V33.4.apk"
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$tools = Join-Path $Sdk "build-tools\$BuildTools"
$jar = Join-Path $Sdk "platforms\$Platform\android.jar"
$src = "app\src\main"
$o = "build\standalone"
if (Test-Path $o) { Remove-Item $o -Recurse -Force }
New-Item -ItemType Directory "$o\classes", "$o\dex" -Force | Out-Null
Copy-Item "$src\res" "$o\res" -Recurse
Copy-Item "$src\AndroidManifest.xml" "$o\AndroidManifest.xml"
function Run($exe, [string[]]$a) { & $exe @a; if ($LASTEXITCODE -ne 0) { throw "$exe failed ($LASTEXITCODE)" } }

Run "$tools\aapt2.exe" @('compile', '--dir', "$o\res", '-o', "$o\compiled.zip")
Run "$tools\aapt2.exe" @('link', '--manifest', "$o\AndroidManifest.xml", '-I', $jar, '-A', "$src\assets", '-o', "$o\resources.apk", "$o\compiled.zip")
$java = Get-ChildItem "$src\java\tw\nine\*.java" | ForEach-Object FullName
Run 'javac' (@('-nowarn', '-Xlint:-options', '-encoding', 'UTF-8', '-source', '8', '-target', '8', '-bootclasspath', "$jar;$tools\core-lambda-stubs.jar", '-d', "$o\classes") + $java)
$classes = Get-ChildItem "$o\classes\tw\nine\*.class" | ForEach-Object FullName
Run "$tools\d8.bat" (@('--min-api', '26', '--lib', $jar, '--output', "$o\dex") + $classes)

# Assemble: resources.apk + classes.dex, restore original icon PNG bytes
$apk = "$o\app.apk"
Copy-Item "$o\resources.apk" $apk
$z = [System.IO.Compression.ZipFile]::Open((Resolve-Path $apk), 'Update')
try {
  [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, (Resolve-Path "$o\dex\classes.dex"), 'classes.dex') | Out-Null
  foreach ($e in @($z.Entries | Where-Object { $_.FullName -like '*/swype_logo.png' })) {
    $name = $e.FullName; $orig = Join-Path $src ($name -replace '-v[0-9]+/', '/')
    $e.Delete()
    $n = $z.CreateEntry($name, [System.IO.Compression.CompressionLevel]::NoCompression)
    $s = $n.Open(); $b = [IO.File]::ReadAllBytes((Resolve-Path $orig)); $s.Write($b, 0, $b.Length); $s.Close()
  }
} finally { $z.Dispose() }

Run "$tools\zipalign.exe" @('-f', '4', $apk, "$o\aligned.apk")
if (-not $Ks) {
  $Ks = "build\dev-test.jks"; $PassFile = "build\dev-test.pass"
  if (-not (Test-Path $Ks)) {
    Set-Content $PassFile 'devtest123' -NoNewline
    Run 'keytool' @('-genkeypair', '-keystore', $Ks, '-storepass', 'devtest123', '-keypass', 'devtest123', '-alias', 'dev', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '3650', '-dname', 'CN=Swype Dev Test')
  }
}
Run "$tools\apksigner.bat" @('sign', '--ks', $Ks, '--ks-pass', "file:$PassFile", '--out', $Out, "$o\aligned.apk")
Run "$tools\apksigner.bat" @('verify', '--print-certs', $Out)
Run "$tools\zipalign.exe" @('-c', '4', $Out)
Write-Host "OK -> $Out"
