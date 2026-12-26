# Helpers for driving ReadyMY on the emulator over adb. Sourced by smoke.sh.
# Needs Git Bash (or any bash), adb, and python on PATH. Coordinates assume the Pixel_7 AVD (1080x2400).
export MSYS_NO_PATHCONV=1
A="${ANDROID_HOME:-D:/Android/Sdk}/platform-tools/adb.exe"
[ -x "$A" ] || A=adb
OUT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/out"
mkdir -p "$OUT"
command -v cygpath >/dev/null && OUT="$(cygpath -m "$OUT")"  # Windows adb cannot read /d/... paths
PKG=com.swe401.readymy

# shot NAME: save the screen as out/NAME.png
shot() { $A shell screencap -p /sdcard/s.png && $A pull /sdcard/s.png "$OUT/$1.png" >/dev/null && echo "shot $1"; }

# center TEXT: print "x y" of the first node whose text or content-desc contains TEXT
center() {
  $A shell rm -f /data/local/tmp/ui.xml
  $A shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1
  $A shell cat /data/local/tmp/ui.xml 2>/dev/null | python -c '
import sys, re
xml, want = sys.stdin.read(), sys.argv[1]
def attr(node, name):  # the attribute value, or "" when the node has none
    m = re.search(" " + name + "=\"([^\"]*)\"", node)
    return m.group(1) if m else ""
for m in re.finditer(r"<node [^>]*>", xml):
    n = m.group(0)
    t, d = attr(n, "text"), attr(n, "content-desc")
    if want in t or want in d:
        x1, y1, x2, y2 = map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", n).groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
' "$1"
}

# tapt TEXT [WAIT]: tap the node with TEXT, or say it is missing
# (up to 3 looks: right after a relaunch the screen dump can come back empty once)
tapt() { local c i; for i in 1 2 3; do c=$(center "$1"); [ -n "$c" ] && break; sleep 1; done; if [ -n "$c" ]; then $A shell input tap $c; sleep "${2:-1.5}"; else echo "miss $1"; fi; }

tap() { $A shell input tap "$1" "$2"; sleep "${3:-1.5}"; }
back() { $A shell input keyevent 4; sleep "${1:-1.5}"; }
home_app() { $A shell am force-stop $PKG; $A shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep "${1:-5}"; }

# nth ID N: print "x y" of the Nth node (1-based) whose resource id ends in ":id/ID", e.g. the 2nd form field input
nth() {
  $A shell rm -f /data/local/tmp/ui.xml
  $A shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1
  $A shell cat /data/local/tmp/ui.xml 2>/dev/null | python -c '
import sys, re
xml, want, n = sys.stdin.read(), ":id/" + sys.argv[1] + "\"", int(sys.argv[2])
hits = [m.group(0) for m in re.finditer(r"<node [^>]*>", xml) if want in m.group(0)]
if len(hits) >= n:
    x1, y1, x2, y2 = map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", hits[n - 1]).groups())
    print((x1 + x2) // 2, (y1 + y2) // 2)
' "$1" "$2"
}

# tapid ID [N] [WAIT]: tap the Nth view with this resource id
tapid() { local c; c=$(nth "$1" "${2:-1}"); if [ -n "$c" ]; then $A shell input tap $c; sleep "${3:-1.5}"; else echo "miss id $1"; fi; }

# type_in N TEXT: tap the Nth form field (view_form_field input) and type TEXT (spaces as %s), then hide the keyboard
# Escape hides the keyboard on most runs; when it does not (seen right after boot), Back hides it. Back is sent only
# while the keyboard is still up, so it never leaves the screen.
hide_keyboard() { $A shell input keyevent 111; sleep 0.4; $A shell dumpsys input_method | grep -q "mInputShown=true" && { $A shell input keyevent 4; sleep 0.4; }; }
type_in() { tapid input "$1" 0.5; $A shell input text "$2"; hide_keyboard; sleep 0.3; }
