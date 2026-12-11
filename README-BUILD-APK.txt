AKASHI MOBILE SCANNER - ANDROID PROJECT

This is the Android app source project. It is designed to connect to the existing Akashi Enterprises V5.5 receiver over local Wi-Fi using the PC IP address and port 8765.

APP FEATURES
- Android camera barcode / QR scanner (ZXing embedded)
- Shop PC address field, e.g. http://192.168.1.25:8765
- Six-digit PIN login using the existing /api/unlock endpoint
- Sends scanned values to /api/scan
- Shows whether the PC accepted the scanned code
- Accepts shared text from Android Share intents as a product reference

IMPORTANT PC REQUIREMENTS
1. Run the Akashi V5.5 Windows application.
2. Open Mobile Scan Inbox so its receiver is running and the PIN is visible.
3. Find the PC's current IPv4 address using CMD > ipconfig.
4. On the phone, join the same Wi-Fi network as the PC.
5. In this app enter http://PC-IP:8765 and the PIN.
6. If Windows Firewall asks, allow Python/Akashi on Private networks. Do not expose port 8765 to the public internet.
7. Review received codes in Akashi's Mobile Scan Inbox and add the product manually after confirming category, price and stock.

BUILD APK FOR FREE WITH GITHUB ACTIONS
This environment does not have Android SDK / Android Gradle build tools and cannot access the internet to download them, so it cannot compile or verify an APK here.
To build using GitHub Actions:
1. Create a new GitHub repository.
2. Upload all files and folders from this project to the repository root.
3. Open the repository's Actions tab.
4. Select 'Build Akashi Mobile APK' and click 'Run workflow'.
5. When complete, open the workflow run and download the 'Akashi-Mobile-Scanner-APK' artifact.
6. Extract the artifact; install app-debug.apk on Android. Allow installation from the browser/files app if Android asks.

LOCAL BUILD
Install Android Studio with Android SDK Platform 35 and JDK 17, then open this folder as a Gradle project and build app > assembleDebug.

SECURITY / LIMITATIONS
- The app uses plain HTTP for local Wi-Fi compatibility. Use it only on a trusted private Wi-Fi network.
- The six-digit PIN is sent to the PC over the local network; do not use this app over public Wi-Fi.
- This app sends barcode/QR text to the existing receiver. Product catalogue lookup depends on the PC having internet access and on catalogue coverage. An unknown code is still sent to the inbox for manual entry.
- Google Lens share of text is supported as an Android share entry point, but shared content is not automatically parsed into a verified product record. Images from Lens are not currently transferred by this native APK.
- No stock quantity, selling price or purchase price is guessed; confirm these on the PC before importing.
