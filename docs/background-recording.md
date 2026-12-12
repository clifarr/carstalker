# Background recording across phone brands

CarStalker records a drive with a foreground service (`connectedDevice`), a partial wake lock and a
poll loop owned by the application, not by a screen. That is the platform-correct baseline. Some
manufacturers add their own battery controls on top of Android, and those can stop a long
recording once the screen turns off.

This page describes what the app can and cannot verify, which settings screens it offers, and the
battery trade-offs. It is guidance, not a claim that every control exists on every firmware.

## What the app verifies

| Fact | Source | Shown as |
| --- | --- | --- |
| Foreground recording service running | The service itself, set only after `startForeground()` succeeds | Active / Not protected / Inactive |
| Standard Android battery exemption | `PowerManager.isIgnoringBatteryOptimizations()` | Not restricted / Android may optimize / Unavailable |
| Background restriction | `ActivityManager.isBackgroundRestricted` (Android 9+) | Reported when available |
| Notification permission and channel | Runtime permission + `NotificationManagerCompat` | Allowed / Disabled / Unknown |
| System battery saver | `PowerManager.isPowerSaveMode()` | On / Off / Unknown |
| Newest sample age | Wall-clock time of the last written sample | "Just now" / "N s ago" |
| Sampling gaps | Monotonic elapsed realtime between poll cycles | Dashboard card + CSV metadata |

**Never shown as on or off:** Xiaomi's "No restrictions", Samsung's Never sleeping apps membership,
OPPO/OnePlus/Realme background activity, Vivo autostart, Huawei/Honor App launch, and every other
proprietary autostart flag. Android has no public API for them. "Android may optimize" is normal
and is not an error: a foreground service keeps recording without an exemption, and the app never
asks for one automatically.

## Manufacturer coverage

| Family | Identification | Button target | Confidence | Fallback |
| --- | --- | --- | --- | --- |
| Xiaomi / Redmi / POCO (HyperOS, MIUI) | `xiaomi`, `redmi`, `poco`, `mi` | Battery action `miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY`, then the MIUI component, then HyperOS 3's per-app `PowerDetailActivity`, then the battery list; Autostart action `miui.intent.action.OP_AUTO_START`, then its component | Tested on a Xiaomi 15T Pro (HyperOS 3): the old activity is gone, `PowerDetailActivity` shows the per-app "No restrictions" choices | Battery list → App info → battery list → Settings |
| Samsung (One UI) | `samsung` | Documented Never sleeping apps (`com.samsung.android.lool`, `activity_type=2`), then the same action without a package, plus App info | Documented | App info → battery list → Settings |
| Google Pixel | `google` | App info | Generic Android | Battery list → Settings |
| OPPO (ColorOS) | `oppo` | App info | Community | Battery list → Settings |
| OnePlus (OxygenOS) | `oneplus` | App info | Community | Battery list → Settings |
| Realme (realme UI) | `realme` | App info | Community | Battery list → Settings |
| Vivo / iQOO | `vivo`, `iqoo` | App info | Community | Battery list → Settings |
| Huawei (EMUI / HarmonyOS) | `huawei` | App info; App launch steps in text | Community | Battery list → Settings |
| Honor (MagicOS) | `honor` (never Huawei) | App info; App launch steps in text | Community | Battery list → Settings |
| Motorola / Lenovo | `motorola`, `moto`, `lenovo` | App info | Generic Android | Battery list → Settings |
| Nothing | `nothing` | App info | Generic Android | Battery list → Settings |
| Sony Xperia | `sony`, `xperia` | App info | Generic Android | Battery list → Settings |
| ASUS / ROG | `asus`, `rog` | App info | Generic Android | Battery list → Settings |
| HMD / Nokia | `hmd`, `nokia` | App info | Generic Android | Battery list → Settings |
| Tecno / Infinix / itel | `tecno`, `infinix`, `itel`, `transsion` | App info | Community | Battery list → Settings |
| ZTE / Nubia / RedMagic | `zte`, `nubia`, `redmagic` | App info | Community | Battery list → Settings |
| TCL | `tcl` | App info | Generic Android | Battery list → Settings |
| Fairphone | `fairphone` | App info | Generic Android | Battery list → Settings |
| Unknown | anything else | App info | Generic Android | Battery list → Settings |

Specific brands are matched before their parent families, so Redmi/POCO are Xiaomi, iQOO is Vivo,
OnePlus is not OPPO and Honor is not Huawei. Mixed case, extra whitespace and blank values are
handled; an unknown phone gets the generic path.

### When guidance appears

- **No observed problem:** guidance lives in **Settings → Recording in the background**. There is
  no dashboard banner and no prompt before a recording, for any manufacturer.
- **Observed gap:** the dashboard names the measured pause and shows the manufacturer's steps
  with their settings buttons. System battery saver is shown too: a green tick when it is off, or
  an explanation and an **Open battery saver settings** button when it is on.
- **Demo mode and short foreground sessions:** no warning.

The manufacturer steps are reference guidance, not a checklist. Opening a settings screen proves
only that an activity was launched, and Android exposes no API for the switches themselves, so the
app never marks a step done or claims one is still outstanding. When an OEM page is unavailable
the app reports the fallback instead of failing silently.

On Xiaomi, HyperOS 3 removed the exported per-app battery activity that older MIUI exposed. The
app therefore tries the MIUI action first, then the old component, then the exported
`PowerDetailActivity` (the screen behind App info → Power, with the per-app "No restrictions"
choices; it needs the app's `package_name` and `uid` extras), then the security-center battery
list, and only then Android's own screens. A general battery list is reported as a fallback so the
button never claims the per-app page opened when it did not.

## Battery trade-offs

- A partial wake lock is held only while a recording runs, and released on stop, failure,
  disconnection cleanup and service destruction.
- A Wi-Fi lock is held only for a TCP/Wi-Fi adapter session. Bluetooth Classic, BLE, USB and demo
  sessions do not take one.
- The app never requests a direct battery-optimisation exemption
  (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`). The default button opens the normal settings
  screen so the user decides.
- No wake-up alarms, periodic WorkManager jobs or sticky restarts are used to fake continuous
  recording.
- The ongoing notification shows the row count and the clock time of the newest sample. If the
  phone freezes the process, that text stops advancing; it is a visibility hint, not proof that
  Android will keep the process alive.

## Testing a phone

1. Connect an adapter and start a recording.
2. Lock the screen for 30–60 minutes.
3. Switch to maps and other apps a few times.
4. Return to the app and check **Settings → Recording in the background** for the newest-sample
   age, and the dashboard for a sampling-pause card.
5. Only if a pause was observed, apply the manufacturer guidance and repeat.

An emulator cannot validate OEM battery behaviour. Please report the brand, model, Android
version, adapter and transport with any failure.
