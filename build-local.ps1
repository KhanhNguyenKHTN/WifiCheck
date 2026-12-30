param(
    [string]$Sdk = $env:ANDROID_HOME,
    [string]$Jdk = $env:JAVA_HOME
)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$tools="$Sdk\build-tools\35.0.0"
$android="$Sdk\platforms\android-35\android.jar"
$env:JAVA_HOME=$Jdk
$src="$PSScriptRoot\app\src\main"
$build="$PSScriptRoot\build"
$tmp="$build\temp-$([guid]::NewGuid().ToString('N').Substring(0,6))"
$java="$Jdk\bin"
$apk="$build\WiFiCheck.apk"
function Invoke-Checked([string]$Program) {
    & $Program @args
    if ($LASTEXITCODE -ne 0) { throw "$Program failed ($LASTEXITCODE)" }
}
New-Item -ItemType Directory -Path "$tmp\gen","$tmp\classes","$tmp\tests" -Force | Out-Null
Invoke-Checked "$java\javac.exe" -encoding UTF-8 -d "$tmp\tests" "$src\java\vn\wificheck\app\Credentials.java" "$PSScriptRoot\tests\CredentialsTest.java"
Invoke-Checked "$java\java.exe" -ea -cp "$tmp\tests" vn.wificheck.app.CredentialsTest
$manifest = [IO.File]::ReadAllText("$src\AndroidManifest.xml").Replace('<manifest ', '<manifest package="vn.wificheck.app" android:versionCode="1" android:versionName="1.0" ')
[IO.File]::WriteAllText("$tmp\AndroidManifest.xml",$manifest)
Invoke-Checked "$tools\aapt2.exe" compile --dir "$src\res" -o "$tmp\res.zip"
Invoke-Checked "$tools\aapt2.exe" link -o "$tmp\resources.apk" -I $android --manifest "$tmp\AndroidManifest.xml" --java "$tmp\gen" --min-sdk-version 29 --target-sdk-version 35 "$tmp\res.zip"
$sources = Get-ChildItem "$src\java","$tmp\gen" -Filter *.java -Recurse | Select-Object -ExpandProperty FullName
Invoke-Checked "$java\javac.exe" -encoding UTF-8 --release 17 -classpath $android -d "$tmp\classes" @sources
Invoke-Checked "$java\jar.exe" cf "$tmp\app.jar" -C "$tmp\classes" .
Invoke-Checked "$java\java.exe" -cp "$tools\lib\d8.jar" com.android.tools.r8.D8 --min-api 29 --lib $android --output $tmp "$tmp\app.jar"
Invoke-Checked "$java\jar.exe" uf "$tmp\resources.apk" -C $tmp classes.dex
Invoke-Checked "$tools\zipalign.exe" -f 4 "$tmp\resources.apk" "$tmp\aligned.apk"
$keystore="$build\local-test.jks"
if (!(Test-Path $keystore)) {
    Invoke-Checked "$java\keytool.exe" -genkeypair -keystore $keystore -storepass android -keypass android -alias localtest -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=WiFi Check Local Test"
}
Invoke-Checked "$java\java.exe" -jar "$tools\lib\apksigner.jar" sign --ks $keystore --ks-pass pass:android --key-pass pass:android --out $apk "$tmp\aligned.apk"
Invoke-Checked "$java\java.exe" -jar "$tools\lib\apksigner.jar" verify --verbose $apk
Write-Output $apk