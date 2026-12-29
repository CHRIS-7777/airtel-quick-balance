# Airtel Quick Balance (test build)

A small Android prototype for the Airtel India *123# flow you described. Tap **Check balance with *123#** and it dials the code. With the menu helper enabled, it looks for the numbered choices **O/G Validity → Bal → Balance → Other Balance** and replies to them. When Airtel returns text such as "Bal:2780.10MB Val:jan25 2027", it saves the balance and validity locally and displays the time of the check.

## What this test can establish

- Whether the Infinix Hot 10 exposes its USSD menus to an Accessibility service.
- Whether the menu labels and reply field match this script.
- Whether the final Airtel response can be parsed.

The value updates when you tap **Check balance**. It is not a continuous background reading. Airtel's USSD response is the source of the number; phone data-usage statistics are not used.

## Get the test APK

The public repository is [CHRIS-7777/airtel-quick-balance](https://github.com/CHRIS-7777/airtel-quick-balance). The [GitHub Actions build](https://github.com/CHRIS-7777/airtel-quick-balance/actions/runs/52500969861) completed successfully. Download the APK from the [test release](https://github.com/CHRIS-7777/airtel-quick-balance/releases/tag/v0.1-test) and open it on the phone to install.

To rebuild it without an Android SDK on your computer, open **Actions → Build APK → Run workflow** in the repository. When the build is green, download the **airtel-quick-balance-debug** artifact. Extract it to get **app-debug.apk**. GitHub's runner provides the Android build tools.

If you already have Android Studio, you can instead open this folder as a Gradle project and build the app debug variant.

## Test on the phone

1. Install the debug APK on the Infinix Hot 10.
2. Open **Airtel Quick Balance** and tap **Enable menu helper**. In Accessibility settings, enable the service named **Airtel Quick Balance**. Android will explain that the service can read and interact with screen content.
3. Return to the app and tap **Check balance with *123#**. Grant phone permission.
4. If the phone asks which SIM to use, select Airtel. Watch the menu. If a step does not proceed automatically, reply manually. Return to the app to read the status and **Last USSD screen**.
5. Share the visible status and last USSD screen (remove your phone number or other private details) if the check stops. The menu matching can then be adjusted to your phone.

The helper only acts during the 90 seconds following a tap on Check balance. The saved balance remains on the device. The app has no internet permission, analytics, or account login.

## Limits

The exact menu and dialer controls vary by carrier and phone software. This prototype compiled in GitHub Actions but has not been run on the Infinix Hot 10 because no phone is connected here. The on-phone test is still needed. This is a personal prototype, not a Google Play release package.

Android references: [Accessibility service](https://developer.android.com/guide/topics/ui/accessibility/service), [text entry action](https://developer.android.com/reference/android/view/accessibility/AccessibilityNodeInfo#ACTION_SET_TEXT). Google Play has [additional requirements](https://support.google.com/googleplay/android-developer/answer/10964491) for apps that use Accessibility services.
