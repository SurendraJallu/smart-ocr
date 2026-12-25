"""Apply local-development iOS permissions for the Smart OCR sample app."""
import plistlib
from pathlib import Path

plist_path = Path(__file__).resolve().parents[1] / "ios" / "Runner" / "Info.plist"
if not plist_path.exists():
    raise SystemExit(f"Info.plist not found: {plist_path}. Run bootstrap_windows.bat first.")

with plist_path.open("rb") as stream:
    settings = plistlib.load(stream)

settings["NSCameraUsageDescription"] = "Smart OCR uses the camera to capture documents for text recognition."
settings["NSPhotoLibraryUsageDescription"] = "Smart OCR accesses photos you select for text recognition."
settings["NSAppTransportSecurity"] = {
    "NSAllowsArbitraryLoads": True,
}

with plist_path.open("wb") as stream:
    plistlib.dump(settings, stream)

print("Applied local-development iOS camera, photo library and HTTP settings.")
print("Before production release, remove NSAllowsArbitraryLoads and use HTTPS.")
