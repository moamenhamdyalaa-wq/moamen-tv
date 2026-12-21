import re, subprocess, time
import xml.etree.ElementTree as ET

def sh(cmd, timeout=180):
    return subprocess.run(cmd, shell=True, capture_output=True, text=True, timeout=timeout).stdout

def dump():
    sh("adb shell uiautomator dump /sdcard/ui.xml")
    return sh("adb shell cat /sdcard/ui.xml")

def center(node):
    b = re.findall(r'-?\d+', node.get('bounds', ''))
    if len(b) < 4:
        return None
    x1, y1, x2, y2 = map(int, b[:4])
    return ((x1 + x2) // 2, (y1 + y2) // 2)

def find(xml, contains=None, cls=None, index=0):
    try:
        root = ET.fromstring(xml)
    except Exception:
        return None
    hits = []
    for node in root.iter('node'):
        if contains and contains in node.get('text', ''):
            hits.append(node)
        elif cls and node.get('class', '') == cls:
            hits.append(node)
    if len(hits) <= index:
        return None
    return center(hits[index])

def tap(xy, wait=4):
    if xy:
        sh("adb shell input tap %d %d" % xy)
    time.sleep(wait)

def shot(name):
    data = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout
    open(name, "wb").write(data)
    print("shot", name, len(data), flush=True)

sh("adb wait-for-device")
time.sleep(3)
sh("adb shell am force-stop com.moamen.tv")
sh("adb shell am start -n com.moamen.tv/.MainActivity")
time.sleep(14)
shot("01-home.png")

tap(find(dump(), cls="android.widget.ImageView", index=0) or (800, 660), wait=12)
shot("02-player.png")
sh("adb shell input keyevent KEYCODE_BACK")
time.sleep(4)

tap(find(dump(), contains="قنوات مباشرة"), wait=10)
shot("03-live.png")

tap(find(dump(), contains="قصصي"), wait=14)
shot("04-stories.png")

xml = dump()
xy = find(xml, contains="الوباء") or find(xml, contains="سافاري")
if xy is None:
    # stories feed may have failed; reload the tab once
    tap(find(dump(), contains="قصصي"), wait=10)
    xy = find(dump(), contains="الوباء") or find(dump(), contains="سافاري")
print("story tap", xy, flush=True)
if xy is None:
    print("NO STORY CARD - launching YouTubeActivity directly", flush=True)
    sh("adb shell am force-stop com.moamen.tv")
    sh("adb shell am start -n com.moamen.tv/.YouTubeActivity --es video_id rVfqKYAdS0E --es title safari")
    time.sleep(18)
else:
    tap(xy, wait=5)
shot("05-story-player.png")
time.sleep(17)
shot("06-story-playing.png")
tap(find(dump(), contains="افتح في يوتيوب"), wait=12)
shot("07-external-open.png")
sh("adb shell dumpsys media.player | head -40")
log = sh("adb logcat -d -v brief | grep -iE 'chromium|WebView|youtube|MediaCodec|moamen' | tail -120")
print("=== LOGCAT ===", flush=True)
print(log[-8000:], flush=True)
