# LyricsFlow derleme (Windows). Kullanim: build.bat  (ya da: powershell -ExecutionPolicy Bypass -File build.ps1)
# Cikti: proje kokunde LyricsFlow-<surum>.jar (normal jar, obfuscation yok). Gunluk: build.log
# JDK 25 ve Gradle onbellegi C:\Users\only2\Documents\LyricsFlow altindan kullanilir; gradle.properties'teki
# Mac JDK yolu (org.gradle.java.home) komut satirindan ezilir, dosyaya dokunulmaz.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root
$log = Join-Path $root 'build.log'
"[$(Get-Date -Format s)] start" | Out-File -Encoding ascii $log
$lf = 'C:\Users\only2\Documents\LyricsFlow'
$env:GRADLE_USER_HOME = Join-Path $lf '.gh'
$jdk = (Get-ChildItem (Join-Path $lf '.jdk25') -Directory | Select-Object -First 1).FullName
if (-not $jdk -or -not (Test-Path (Join-Path $jdk 'bin\javac.exe'))) { 'JDK 25 bulunamadi' | Tee-Object -Append $log; exit 1 }
$env:JAVA_HOME = $jdk
$env:Path = (Join-Path $jdk 'bin') + ';' + $env:Path
"JAVA_HOME=$jdk" | Out-File -Append -Encoding ascii $log
$ErrorActionPreference = 'Continue'
Remove-Item (Join-Path $root 'build\libs\*.jar') -Force -ErrorAction SilentlyContinue
$jh = $jdk -replace '\\', '/'
& cmd /c ".\gradlew.bat build --no-daemon --console=plain --stacktrace `"-Dorg.gradle.java.home=$jh`" >> build.log 2>&1"
$ok = ($LASTEXITCODE -eq 0)
if ($ok) {
  $jar = Get-ChildItem (Join-Path $root 'build\libs') -Filter 'LyricsFlow-*.jar' | Where-Object { $_.Name -notlike '*sources*' -and $_.Name -notlike '*-dev*' } | Select-Object -First 1
  if ($jar) {
    Get-ChildItem $root -Filter 'LyricsFlow-*.jar' -ErrorAction SilentlyContinue | Remove-Item -Force -ErrorAction SilentlyContinue
    Copy-Item $jar.FullName (Join-Path $root $jar.Name) -Force
    "JAR=$($jar.Name)" | Out-File -Append -Encoding ascii $log
    "EXIT=0" | Out-File -Append -Encoding ascii $log
    "Bitti. BASARILI -> $($jar.Name)"
    exit 0
  }
}
"EXIT=1" | Out-File -Append -Encoding ascii $log
"Bitti. HATA - build.log'a bak."
exit 1
