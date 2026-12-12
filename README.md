# PrintDeck (Phase 1) - HP LaserJet M1005 MFP over USB OTG, no plugins

Protocol: XQX (per the open-source foo2xqx project: HP LaserJet M1005 MFP is listed under FOO2XQX).
The native encoder reuses jbig.c/jbig_ar.c and the stream layout from foo2xqx and is verified
byte-for-byte against the real foo2xqx (tests/run_golden.sh). Hardware printing is NOT yet tested.

## Build
Open in Android Studio (needs NDK + CMake from SDK Manager), run on a phone with USB host.
Connect: phone -> OTG adapter -> USB-A to USB-B cable -> printer. Tap the button.

## Verify encoder
    git clone https://github.com/koenkooi/foo2zjs && FOO2ZJS=$PWD/foo2zjs tests/run_golden.sh

## Notes
- Only the printer-class interface is claimed; the scanner is untouched.
- Firmware: foo2zjs only uploads firmware for the P1005/P1007; the M1005 MFP is not in that list,
  so none is sent. If the printer ignores jobs, log the Device ID (shown in the app) and report it.
- License: jbig.c (JBIG-KIT) and the XQX layout derive from GPL-2.0 foo2zjs. Distribute this app under GPL-2.0.
- Next: PDF/image rendering, print dialog UI, queue, status polling, XQX options (density, economode).

## Get an installable APK without Android Studio
1. Create a new GitHub repo and push this folder (the .github/workflows/build.yml is included).
2. Open the repo's Actions tab -> "Build APK" -> wait about 5-8 minutes.
3. Open the finished run, download the artifact "PrintDeck-debug-apk", unzip it, and copy app-debug.apk to the phone.
4. On the phone allow "Install unknown apps" for your file manager/browser, then install.
(Debug APKs are signed with a debug key automatically, which is fine for testing.)
