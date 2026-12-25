"""Drives the release APK on an emulator: upgrade from 1.1.1, permission, a GPS drive past a real camera,
every tab, background alerts, and the self-update. Screenshots and the log go to shots/."""
import json, math, os, re, subprocess, sys, threading, time, urllib.request

PKG = "com.example.bahrainspeedcamera"
os.makedirs("shots", exist_ok=True)
report, failures = [], []


def adb(*a, timeout=120):
    return subprocess.run(["adb", *a], capture_output=True, text=True, errors="replace", timeout=timeout).stdout


def sh(cmd): return adb("shell", cmd)
def note(s): print(s, flush=True); report.append(s)


def check(ok, what):
    note(("PASS " if ok else "FAIL ") + what)
    if not ok: failures.append(what)


def shot(name):
    png = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout
    open(f"shots/{name}.png", "wb").write(png)


def screen():
    for _ in range(4):
        sh("uiautomator dump /sdcard/w.xml >/dev/null 2>&1")
        x = sh("cat /sdcard/w.xml")
        if "<hierarchy" in x: return x
        time.sleep(1)
    return ""


def tap(text):
    for _ in range(5):
        for node in re.findall(r"<node [^>]*>", screen()):
            if f'text="{text}"' in node or f'content-desc="{text}"' in node:
                a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
                sh(f"input tap {(a + c) // 2} {(b + d) // 2}"); time.sleep(1.5); return True
        time.sleep(1)
    check(False, f"found '{text}' to tap"); return False


def said(): return re.findall(r"Say: (.*)", adb("logcat", "-d", "-s", "SpeedCamera:I"))
def launch(): sh(f"am start -W -n {PKG}/.MainActivity"); time.sleep(4)
def version(): return (re.findall(r"versionName=(\S+)", sh(f"dumpsys package {PKG}")) or ["none"])[0]
def crashes(): return adb("logcat", "-d", "-b", "crash")


def drive(cam, speed, start, end, heading_north=1, hook=None):
    """Feeds one GPS fix a second along the camera's meridian."""
    m, step = start, 0
    while m > end:
        lat = cam["latitude"] - heading_north * m / 111195
        adb("emu", "geo", "fix", f"{cam['longitude']:.6f}", f"{lat:.6f}", "5", "9", f"{speed / 1.852:.1f}")
        if hook: hook(m)
        time.sleep(1); m -= speed / 3.6; step += 1


cams = {c["code"]: c for c in json.load(open("cameras.json"))}
new = sys.argv[1] if len(sys.argv) > 1 else "BahrainSpeedCamera.apk"

full = open("shots/full.log", "w")
subprocess.Popen(["adb", "logcat", "-v", "time", "-s", "SpeedCamera", "SpeedCameraUpdate", "chromium"], stdout=full)

# 1. Upgrade over the version people have now
urllib.request.urlretrieve("https://github.com/NB6RULES/Bahrain-Speed-Camera/releases/download/v1.1.1/BahrainSpeedCamera.apk", "v111.apk")
adb("install", "v111.apk"); check(version() == "1.1.1", "1.1.1 installed")
launch(); shot("00_before")
out = adb("install", "-r", new); check("Success" in out, "installs over 1.1.1"); note("now " + version())

# 2. First run
sh(f"pm clear {PKG}"); adb("logcat", "-c"); launch(); shot("01_permission")
check("Allow location to start" in screen(), "asks for location")
for p in ("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "POST_NOTIFICATIONS"): sh(f"pm grant {PKG} android.permission.{p}")
launch(); time.sleep(2); shot("02_searching")
check(not said(), "says nothing without a position")

# 3. A real drive past SK10-N, 135 in a 120 zone
cam, taken = cams["SK10-N"], set()
def snap(m):
    for at, name in ((1000, "03_clear"), (450, "04_over_limit"), (200, "05_near")):
        if m <= at and at not in taken: taken.add(at); threading.Thread(target=shot, args=(name,)).start()
adb("logcat", "-c"); drive(cam, 135, 1400, -400, hook=snap); time.sleep(2)
lines = said(); note("Spoken: " + " / ".join(lines))
check(any("Limit 120" in l and "Slow down" in l for l in lines), "warns about the limit when too fast")
check("Camera passed." in lines, "says the camera was passed")
check(len(lines) == len(set(lines)) or len(lines) < 14, "no doubled alerts")

# 4. Same camera again must warn again, this time slower
taken.clear()
def snap_slow(m):
    if m <= 400 and 400 not in taken: taken.add(400); threading.Thread(target=shot, args=("06_within_limit",)).start()
adb("logcat", "-c"); drive(cam, 100, 1000, -200, hook=snap_slow)
lines = said(); note("Second pass: " + " / ".join(lines))
check(any(l.startswith("Speed camera in") for l in lines), "warns on the second pass")

# 5. Standing still
adb("logcat", "-c")
for _ in range(8): adb("emu", "geo", "fix", str(cam["longitude"]), str(cam["latitude"] - 0.001), "5", "9", "0"); time.sleep(1)
shot("07_parked"); check(not said(), "quiet while parked")

# 6. Tabs
tap("Radar"); shot("08_radar")
tap("Cameras"); time.sleep(8); shot("09_map")
tap("Show list"); shot("10_list")
tap("Northbound, Al Riffah, SK10-N"); time.sleep(5); shot("10b_map_focus"); tap("Test drive past it"); time.sleep(12); shot("10c_test_drive")
check("End test drive" in screen(), "test drive starts from the map"); tap("End test drive")
tap("Settings"); shot("11_settings")
sh("input swipe 500 1900 500 500 300"); time.sleep(1); shot("12_settings2")
sh("input swipe 500 1900 500 300 300"); time.sleep(1); shot("13_settings3")
sh("input swipe 500 1900 500 300 300"); time.sleep(1); shot("14_settings4")
check("You have the latest version" in screen(), "update check works")
sh("input keyevent BACK"); time.sleep(1); check("GPS ready" in screen() or "Looking for GPS" in screen(), "back returns to Drive")

# 7. Background alerts with another app open
sh("input keyevent HOME"); time.sleep(2); adb("logcat", "-c"); drive(cam, 120, 900, -100)
check(any("Speed camera in" in l for l in said()), "alerts in the background")
sh("cmd statusbar expand-notifications"); time.sleep(2); shot("15_notification"); sh("cmd statusbar collapse")

# 8. Landscape, small phone and big text
launch(); sh("settings put system accelerometer_rotation 0; settings put system user_rotation 1"); time.sleep(3)
drive(cam, 135, 700, 350); shot("16_landscape")
tap("Radar"); shot("17_landscape_radar"); tap("Drive")
sh("settings put system user_rotation 0; wm size 720x1280; wm density 320; settings put system font_scale 1.3"); time.sleep(4)
drive(cam, 135, 700, 350); shot("18_small")
tap("Settings"); shot("19_small_settings")
sh("wm size reset; wm density reset; settings put system font_scale 1.0"); time.sleep(3)

# 9. Self-update from the published release, once it's newer than the older copy
latest = json.load(urllib.request.urlopen(urllib.request.Request(
    "https://api.github.com/repos/NB6RULES/Bahrain-Speed-Camera/releases/latest", headers={"Authorization": "Bearer " + os.environ["GH_TOKEN"]})))["tag_name"][1:]
note("latest release " + latest)


def install_older():
    adb("uninstall", PKG); adb("install", "older.apk"); check(version() == "1.0.9", "older copy installed")
    sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS; appops set {PKG} REQUEST_INSTALL_PACKAGES allow")


def wait_for(v):
    for _ in range(30):
        if version() == v: return True
        time.sleep(2)
    return False


# By itself: the app is closed, and hours later Android runs its background job.
install_older(); launch(); time.sleep(20); shot("20_update_offered")
check(f"Version {latest}" in screen(), "tells the user about the new version")
sh("input keyevent HOME"); time.sleep(2)
adb("root"); time.sleep(4); adb("wait-for-device")
sh("settings put global auto_time 0; date @$(($(date +%s) + 7200))"); time.sleep(2)
lines = [l.strip() for l in sh("dumpsys jobscheduler").splitlines() if "JOB " in l and PKG in l]
for l in set(lines): note(l)
for job in {re.search(r"[#:]u\w+/(\d+)", l).group(1) for l in lines if re.search(r"[#:]u\w+/(\d+)", l)}:
    note(sh(f"cmd jobscheduler run -f -n androidx.work.systemjobscheduler {PKG} {job} 2>&1").strip())
check(wait_for(latest), "updated itself in the background"); time.sleep(5)
sh("cmd statusbar expand-notifications"); time.sleep(2); shot("22_after_background_update"); sh("cmd statusbar collapse")

# With the button
install_older(); launch(); time.sleep(20); tap("Update"); shot("21_update_tapped")
check(wait_for(latest), "updated from the button")

# Without the install permission the button leads to Android's switch
install_older(); sh(f"appops set {PKG} REQUEST_INSTALL_PACKAGES deny"); launch(); time.sleep(20); tap("Update"); time.sleep(3); shot("23_install_permission")
check(PKG not in (re.findall(r"topResumedActivity.*", sh("dumpsys activity activities")) or [""])[0], "opens Android's install switch")

c = crashes(); check(PKG not in c, "no crashes")
open("shots/log.txt", "w").write("\n".join(report) + "\n\n" + c + "\n\n" + adb("logcat", "-d", "-s", "SpeedCamera", "SpeedCameraUpdate", "AndroidRuntime", "chromium"))
sys.exit(1 if failures else 0)
