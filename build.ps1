$env:JAVA_HOME='D:\Program Files\Android\Android Studio\jbr'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
$SDK='C:\Users\Windows11\AppData\Local\Android\Sdk'
$BT="$SDK\build-tools\36.0.0"
$AJ="$SDK\platforms\android-37.0\android.jar"
$API='D:\Users\Windows11\Documents\deepseek-harness\default-workspace\xmod\libs\api-82.jar'
$root='D:\Users\Windows11\Documents\deepseek-harness\default-workspace\appinset'
$py='C:\Users\Windows11\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe'

Remove-Item -Recurse -Force "$root\out" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path "$root\out\classes" | Out-Null
New-Item -ItemType Directory -Force -Path "$root\out\dex" | Out-Null

$srcs = (Get-ChildItem -Recurse "$root\src" -Filter *.java | ForEach-Object { $_.FullName })
& "$env:JAVA_HOME\bin\javac.exe" -nowarn -source 8 -target 8 -bootclasspath $AJ -classpath $API -d "$root\out\classes" $srcs 2>&1 | Out-Null
"javac=$LASTEXITCODE"
if ($LASTEXITCODE -ne 0) { exit 1 }

$classes = (Get-ChildItem -Recurse "$root\out\classes" -Filter *.class | ForEach-Object { $_.FullName })
& "$BT\d8.bat" --lib $AJ --lib $API --min-api 27 --output "$root\out\dex" $classes 2>&1 | Out-Null
"d8=$LASTEXITCODE"
if ($LASTEXITCODE -ne 0) { exit 1 }

& "$BT\aapt2.exe" compile --dir "$root\res" -o "$root\out\res.zip" 2>&1 | Out-Null
"compile=$LASTEXITCODE"
& "$BT\aapt2.exe" link -o "$root\out\base.apk" --manifest "$root\AndroidManifest.xml" -I $AJ -A "$root\assets" -R "$root\out\res.zip" --auto-add-overlay --min-sdk-version 27 --target-sdk-version 30 2>&1 | Out-Null
"aapt2=$LASTEXITCODE"
if ($LASTEXITCODE -ne 0) { exit 1 }

& $py -c "
import zipfile, shutil, os
root = r'$root/out'
shutil.copyfile(os.path.join(root,'base.apk'), os.path.join(root,'unsigned.apk'))
with zipfile.ZipFile(os.path.join(root,'unsigned.apk'),'a',zipfile.ZIP_DEFLATED) as z:
    z.write(os.path.join(root,'dex','classes.dex'),'classes.dex')
print('dex added')
"

& "$BT\zipalign.exe" -f 4 "$root\out\unsigned.apk" "$root\out\aligned.apk" 2>&1 | Out-Null
& "$BT\apksigner.bat" sign --ks 'D:\Users\Windows11\Documents\deepseek-harness\default-workspace\xmod\out\key.jks' --ks-pass pass:android --key-pass pass:android --out "$root\out\signed.apk" "$root\out\aligned.apk" 2>&1 | Out-Null
"sign=$LASTEXITCODE"
Get-ChildItem "$root\out\signed.apk" | Select-Object FullName,Length
