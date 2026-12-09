# build backend jar with bundled maven
$env:JAVA_HOME = Split-Path (Split-Path (Get-Command java).Source)
$mvn = "C:\Users\11607\Documents\deepseek-harness\default-workspace\campusmind\tools\apache-maven-3.9.11\bin\mvn.cmd"
$settings = "C:\Users\11607\Documents\deepseek-harness\default-workspace\campusmind\tools\maven-settings.xml"
& $mvn -s $settings -q -DskipTests clean package 2>&1 | Out-Host
exit $LASTEXITCODE
