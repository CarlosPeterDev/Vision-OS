"""Finds a control on the emulator by what it says.

ui.py tap 'text' [seconds]     tap a clickable control containing the text
ui.py press 'text' [seconds]   tap where exactly this text is, for rows whose title is not itself clickable
ui.py button 'text' [seconds]  tap a clickable control saying exactly this
ui.py read 'regex' [seconds]   print the first text that fully matches
"""
import re, subprocess, sys, time
import xml.etree.ElementTree as ET

def nodes():
    subprocess.run(['adb', 'shell', 'uiautomator', 'dump', '/sdcard/ui.xml'], capture_output=True)
    text = subprocess.run(['adb', 'shell', 'cat', '/sdcard/ui.xml'], capture_output=True, text=True).stdout
    try:
        return list(ET.fromstring(text).iter('node'))
    except ET.ParseError:
        return []

def drag(x, start, stop):
    """Moves a list and rests before letting go, so it does not fly past rows as a swipe would."""
    def touch(kind, at):
        subprocess.run(['adb', 'shell', 'input', 'motionevent', kind, x, str(at)])
    touch('DOWN', start)
    for step in range(1, 6):
        touch('MOVE', start + (stop - start) * step // 5)
    time.sleep(0.4)
    touch('MOVE', stop)
    touch('UP', stop)

if sys.argv[1] == 'top':
    # Back to the top of whatever list is showing, whichever way the screen is held.
    found = nodes()
    if not found:
        sys.exit(1)
    _, _, width, height = map(int, re.findall(r'\d+', found[0].get('bounds')))
    for _ in range(15):
        subprocess.run(['adb', 'shell', 'input', 'swipe', str(width // 2), str(height * 2 // 5),
                        str(width // 2), str(height * 9 // 10), '200'])
    sys.exit(0)

mode, wanted = sys.argv[1], sys.argv[2]
limit = float(sys.argv[3]) if len(sys.argv) > 3 else 40
end = time.time() + limit
seen = []
swipes = 0
while time.time() < end:
    found = nodes()
    seen = [n.get('text') for n in found if n.get('text')]
    for node in found:
        if mode == 'read':
            if re.fullmatch(wanted, node.get('text') or ''):
                print(node.get('text'))
                sys.exit(0)
            continue
        said = ((node.get('text') or '') + ' ' + (node.get('content-desc') or '')).lower()
        if mode in ('press', 'button'):
            # Exact words only: Nexus's own instructions mention Android's menu names too.
            matches = wanted.lower() in ((node.get('text') or '').lower(), (node.get('content-desc') or '').lower())
        else:
            matches = wanted.lower() in said
        if matches and (mode == 'press' or node.get('clickable') == 'true'):
            x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds')))
            if y2 - y1 > 4:
                subprocess.run(['adb', 'shell', 'input', 'tap', str((x1 + x2) // 2), str((y1 + y2) // 2)])
                print('tapped', said, file=sys.stderr)
                sys.exit(0)
    if mode == 'press' and swipes % 4 == 0:
        print('looking for', wanted, '| now showing:', seen[1:4], file=sys.stderr)
    # Swipe within whatever size the screen is right now.
    if found and mode != 'read':
        _, _, width, height = map(int, re.findall(r'\d+', found[0].get('bounds')))
        x, y = str(width // 2), (height * 3 // 4, height // 3)
        # Down the list for a long way, then back, in case the row was above.
        if swipes // 30 % 2:
            y = y[::-1]
        swipes += 1
        drag(x, y[0], y[1])
    time.sleep(2)
print('not found:', wanted, '| on screen:', seen[:40], file=sys.stderr)
sys.exit(1)
