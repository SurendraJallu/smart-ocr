"""Configure Android and iOS platform files for local HTTP development only."""
import plistlib
import xml.etree.ElementTree as ET
from pathlib import Path

root = Path(__file__).resolve().parents[1]
android_manifest = root / "android" / "app" / "src" / "main" / "AndroidManifest.xml"
ios_plist = root / "ios" / "Runner" / "Info.plist"

if not android_manifest.exists() or not ios_plist.exists():
    raise SystemExit("Native folders missing. Run bootstrap_windows.bat first.")

android_ns = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", android_ns)
tree = ET.parse(android_manifest)
manifest = tree.getroot()
internet_name = f"{{{android_ns}}}name"
permission_exists = any(
    element.tag == "uses-permission" and element.get(internet_name) == "android.permission.INTERNET"
    for element in manifest
)
if not permission_exists:
    permission = ET.Element("uses-permission", {internet_name: "android.permission.INTERNET"})
    application = manifest.find("application")
    manifest.insert(list(manifest).index(application) if application is not None else len(manifest), permission)
application = manifest.find("application")
if application is not None:
    application.set(f"{{{android_ns}}}usesCleartextTraffic", "true")
tree.write(android_manifest, encoding="utf-8", xml_declaration=True)

with ios_plist.open("rb") as stream:
    settings = plistlib.load(stream)
settings["NSCameraUsageDescription"] = "Smart OCR uses the camera to capture documents for text recognition."
settings["NSPhotoLibraryUsageDescription"] = "Smart OCR accesses photos you select for text recognition."
settings["NSAppTransportSecurity"] = {"NSAllowsArbitraryLoads": True}
with ios_plist.open("wb") as stream:
    plistlib.dump(settings, stream)

print("Configured Android INTERNET permission and local cleartext HTTP.")
print("Configured iOS camera/photo permissions and local ATS HTTP exception.")
print("Remove cleartext/ATS exceptions and use HTTPS before production release.")
