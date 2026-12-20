import re, subprocess, sys, time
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
        text = node.get('text', '')
        node_cls = node.get('class', '')
        if contains and contains in text:
            hits.append(node)
        elif cls and node_cls == cls:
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
    with open(name, "wb") as f:
        f.write(data)
    print("shot", name, len(data))

sh("adb wait-for-device")
time.sleep(3)
sh("adb shell settings put global window_animation_scale 0")
sh("adb shell am force-stop com.moamen.tv")
sh("adb shell am start -n com.moamen.tv/.MainActivity")
time.sleep(14)
shot("01-home.png")

xml = dump()
card = find(xml, cls="android.widget.ImageView", index=0)
tap(card if card else (800, 660), wait=12)
shot("02-player.png")

sh("adb shell input keyevent KEYCODE_BACK")
time.sleep(3)
xml = dump()
live = find(xml, contains="قنوات مباشرة")
tap(live, wait=10)
shot("03-live.png")

xml = dump()
menu = find(xml, contains="More options") or find(xml, contains="خيارات")
tap(menu, wait=3)
xml = dump()
imp = find(xml, contains="استيراد")
tap(imp, wait=3)
shot("06-import-dialog.png")
sh("adb shell input keyevent KEYCODE_BACK")
time.sleep(2)

xml = dump()
stories = find(xml, contains="قصصي")
tap(stories, wait=12)
shot("07-stories.png")

xml = dump()
first = find(xml, cls="android.widget.ImageView", index=0)
tap(first if first else (800, 500), wait=14)
shot("08-story-player.png")
sh("adb shell input keyevent KEYCODE_BACK")
time.sleep(3)

xml = dump()
mine = find(xml, contains="روابطي")
tap(mine, wait=6)
shot("04-my-links.png")

xml = dump()
card = find(xml, cls="android.widget.ImageView", index=0)
tap(card if card else (800, 500), wait=16)
shot("05-my-link-web.png")
