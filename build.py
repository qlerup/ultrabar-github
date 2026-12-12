"""Build with JDK 17+, Android 35 and Build Tools 35.0.x."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

root = Path(__file__).resolve().parent
tools = Path(os.environ["ANDROID_BUILD_TOOLS"])
android = Path(os.environ["ANDROID_JAR"])
suffix = ".exe" if os.name == "nt" else ""

def run(*args):
    subprocess.run([str(x) for x in args], check=True)

with tempfile.TemporaryDirectory() as tmp:
    work = Path(tmp)
    for folder in ["classes","res/drawable","assets"]:
        (work/folder).mkdir(parents=True)
    shutil.copy(root/"icon.png", work/"res/drawable/icon.png")
    shutil.copy(root/"widget.json", work/"assets/ultrabar-widgets.json")
    run(tools/("aapt"+suffix),"package","-f","-M",root/"AndroidManifest.xml",
        "-S",work/"res","-A",work/"assets","-I",android,"-F",work/"base.apk")
    run("javac","-encoding","UTF-8","-source","8","-target","8","-classpath",android,
        "-d",work/"classes",*sorted((root/"src").glob("*.java")))
    run("java","-cp",tools/"lib/d8.jar","com.android.tools.r8.D8","--min-api","26",
        "--lib",android,"--output",work,*sorted((work/"classes").rglob("*.class")))
    with zipfile.ZipFile(work/"base.apk","a") as apk:
        apk.write(work/"classes.dex","classes.dex")
    run(tools/("zipalign"+suffix),"-f","4",work/"base.apk",work/"aligned.apk")
    signer = tools/"lib/apksigner.jar"
    out = root/"app.apk"
    run("java","-jar",signer,"sign","--ks",os.environ["WIDGET_KEYSTORE"],"--ks-pass",
        "env:WIDGET_PASSWORD","--v2-signing-enabled","true","--out",out,work/"aligned.apk")
    run("java","-jar",signer,"verify","--verbose","--print-certs",out)
