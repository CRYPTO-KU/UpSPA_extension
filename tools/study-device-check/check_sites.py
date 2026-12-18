"""Signed-out form checks in Android Chrome. Types nothing, submits nothing, reads no field values."""
import json, pathlib, re, subprocess, sys, time, urllib.request
import xml.etree.ElementTree as ET

CHROME, STUDY = "com.android.chrome", "com.upspa.mobile.study"
SERVICE = f"{STUDY}/com.upspa.mobile.autofill.UpspaAutofillService"
PORT = 9222
STRUCTURES = {}
COOKIE_BUTTON = r"^(essential cookies only|reject all|decline|only necessary cookies)$"
SITES = {
    "overleaf": ("https://www.overleaf.com/register", "https://www.overleaf.com/login"),
    "google": ("https://accounts.google.com/signup", "https://accounts.google.com/signin"),
    "ebay": ("https://signup.ebay.com/pa/crte", "https://signin.ebay.com/"),
    "linkedin": ("https://www.linkedin.com/signup", "https://www.linkedin.com/uas/connect/user-signin"),
    "dropbox": ("https://www.dropbox.com/register", "https://www.dropbox.com/login"),
    "n11": ("https://www.n11.com/uye-ol", "https://www.n11.com/giris-yap"),
    "quora": ("https://www.quora.com/", "https://www.quora.com/login"),
    "microsoft": ("https://signup.live.com/signup", "https://login.live.com/"),
    "canva": ("https://www.canva.com/signup", "https://www.canva.com/login"),
    "booking": ("https://account.booking.com/register", "https://account.booking.com/sign-in"),
}
# One tap to reveal an email form. Nothing is entered.
EMAIL_BUTTON = r"^(continue|sign up|log in|sign in|use|continue with)\b.*\bemail\b"
DUMP = (pathlib.Path(__file__).parent / "dump_form.js").read_text()


def adb(*args, check=True, timeout=60):
    done = subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout)
    if check and done.returncode:
        raise RuntimeError(f"adb {args[0]} {args[1] if len(args) > 1 else ''}: {done.stderr.strip()[:200]}")
    return done.stdout


def shell(command, **kw):
    return adb("shell", command, **kw)


def verdict(log):
    """Last UpSPA decision in a logcat extract."""
    found = re.findall(r"study (locked response|no response reason=([a-z-]+))", log)
    if not found:
        return "no callback"
    return "OFFERED" if found[-1][0] == "locked response" else f"declined: {found[-1][1]}"


def structure(log):
    """The last structure Chrome reported for a declined request. It contains no field values."""
    lines = [m.group(1) for m in re.finditer(r"UpspaStructure\s*:\s*(.*)", log)]
    starts = [i for i, line in enumerate(lines) if line.startswith("begin")]
    return [line.strip() for line in lines[starts[-1]:]][:60] if starts else []


def ui_nodes():
    shell("uiautomator dump /sdcard/ui.xml", check=False)
    text = adb("exec-out", "cat", "/sdcard/ui.xml", check=False)
    try:
        return list(ET.fromstring(text[text.index("<?xml"):]).iter("node"))
    except (ValueError, ET.ParseError):
        return []


def center(bounds):
    a, b, c, d = map(int, re.fullmatch(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", bounds).groups())
    return (a + c) // 2, (b + d) // 2


def tap_text(pattern, tries=8):
    for _ in range(tries):
        for node in ui_nodes():
            label = node.get("text") or node.get("content-desc") or ""
            if re.search(pattern, label, re.I):
                x, y = center(node.get("bounds"))
                shell(f"input tap {x} {y}")
                return label
        time.sleep(2)
    return None


def close_help_tip():
    for node in ui_nodes():
        if node.get("resource-id") == f"{CHROME}:id/message":
            x, y = center(node.get("bounds"))
            shell(f"input tap {x} {y}")
            time.sleep(2)
            return not any(n.get("resource-id") == f"{CHROME}:id/message" for n in ui_nodes())
    return False


def targets():
    # Chrome can drop the debugging connection briefly. Asking again does not reload any site.
    for attempt in range(6):
        try:
            return json.load(urllib.request.urlopen(f"http://127.0.0.1:{PORT}/json/list", timeout=10))
        except OSError:
            if attempt == 5:
                raise
            time.sleep(3)
            adb("forward", f"tcp:{PORT}", "localabstract:chrome_devtools_remote", check=False)


def open_autofill_settings():
    shell("am start -W -a android.intent.action.APPLICATION_PREFERENCES -c android.intent.category.DEFAULT "
          f"-c android.intent.category.APP_BROWSER -c android.intent.category.PREFERENCE -p {CHROME}", check=False)
    time.sleep(5)


def choice_checked(nodes, pattern):
    """Whether the radio button on the same row as the label is selected."""
    label = next((n for n in nodes if re.search(pattern, n.get("text") or "", re.I)), None)
    if label is None:
        return None
    y = center(label.get("bounds"))[1]
    radios = [n for n in nodes if n.get("checkable") == "true"]
    if not radios:
        return None
    return min(radios, key=lambda n: abs(center(n.get("bounds"))[1] - y)).get("checked") == "true"


class Page:
    def __init__(self, url):
        import websocket
        self.ws, self.n = websocket.create_connection(url, timeout=30, suppress_origin=True), 0

    def call(self, method, **params):
        self.n += 1
        self.ws.send(json.dumps({"id": self.n, "method": method, "params": params}))
        while True:
            reply = json.loads(self.ws.recv())
            if reply.get("id") == self.n:
                if "error" in reply:
                    raise RuntimeError(f"{method}: {reply['error'].get('message')}")
                return reply["result"]

    def js(self, expression):
        got = self.call("Runtime.evaluate", expression=expression, returnByValue=True)
        if "exceptionDetails" in got:
            detail = got["exceptionDetails"]
            raise RuntimeError("page script failed: " + str(detail.get("exception", {}).get("description") or detail.get("text"))[:200])
        return got["result"].get("value")

    def tap(self, expression):
        spot = self.js(f"(() => {{ const e = {expression}; if (!e) return null; e.scrollIntoView({{block:'center'}});"
                       " const b = e.getBoundingClientRect(); return [b.x + b.width / 2, b.y + b.height / 2]; })()")
        if spot:
            time.sleep(0.5)
            self.call("Input.synthesizeTapGesture", x=spot[0], y=spot[1])
        return bool(spot)


def setup(report):
    report["android"] = shell("getprop ro.build.version.release").strip() + " API " + shell("getprop ro.build.version.sdk").strip()
    version = re.search(r"versionName=(\S+)", shell(f"dumpsys package {CHROME}"))
    report["chrome"] = version.group(1) if version else None
    shell(f"am set-debug-app --persistent {CHROME}")
    shell("echo '_ --disable-fre --no-first-run --no-default-browser-check' > /data/local/tmp/chrome-command-line")
    shell(f"settings put secure autofill_service {SERVICE}")
    report["autofill_service"] = shell("settings get secure autofill_service").strip()
    shell(f"am force-stop {CHROME}")
    shell(f"am start -W -a android.intent.action.VIEW -d about:blank -p {CHROME}")
    time.sleep(8)
    tap_text(r"^no thanks$", tries=2)
    open_autofill_settings()
    report["chrome_setting"] = tap_text(r"^autofill using another service$")
    if report["chrome_setting"]:
        time.sleep(4)
        # Match the button exactly: the explanation above it also starts with "Restart Chrome".
        report["chrome_restart"] = tap_text(r"^restart( chrome)?$", tries=4)
        time.sleep(8)
        open_autofill_settings()
        report["third_party_selected"] = choice_checked(ui_nodes(), r"^autofill using another service$")
    else:
        report["settings_screen"] = [n.get("text") for n in ui_nodes() if n.get("text")][:25]
    shell(f"am force-stop {CHROME}")
    shell(f"am start -W -a android.intent.action.VIEW -d about:blank -p {CHROME}")
    time.sleep(8)
    adb("forward", f"tcp:{PORT}", "localabstract:chrome_devtools_remote")


def open_page(url):
    before = set()
    try:
        before = {t["id"] for t in targets()}
    except OSError:
        pass
    shell(f"am start -W -a android.intent.action.VIEW -d '{url}' -p {CHROME}")
    time.sleep(12)
    pages = [t for t in targets() if t["type"] == "page"]
    fresh = [t for t in pages if t["id"] not in before]
    if not fresh:
        # Never fall back to another tab: that would report one site's form under another's name.
        raise RuntimeError("Chrome did not open a new tab for this page")
    return fresh[0]


def probe(page, dump):
    """Tap the first identifier and password fields and record UpSPA's decision. Selects nothing."""
    result = {}
    usable = [(i, f) for i, f in enumerate(dump["fields"]) if f["shown"] and not f["disabled"] and not f["readonly"]]
    picks = {
        "identifier": next((i for i, f in usable if f["type"] == "email"), None),
        "password": next((i for i, f in usable if f["type"] == "password"), None),
    }
    if picks["identifier"] is None:
        picks["identifier"] = next((i for i, f in usable if f["type"] in ("text", "tel")), None)
    for kind, index in picks.items():
        if index is None:
            result[kind] = "no visible field"
            continue
        adb("logcat", "-c")
        element = f"window.__upspaFields[{index}]"
        page.tap(element)
        time.sleep(5)
        focused = page.js(f"(() => {{ const e = {element}; return e.getRootNode().activeElement === e; }})()")
        log = adb("logcat", "-d", "-s", "UpspaAutofill:I", "UpspaStructure:I")
        result[kind] = verdict(log) if focused else "field did not take focus; " + verdict(log)
        if structure(log):
            STRUCTURES[kind] = structure(log)
        if focused and structure(log) and structure(log)[0].startswith("begin windows=2"):
            # Chrome's help tip was open. Close it with a real touch, then ask once more.
            closed = close_help_tip()
            page.js(f"{element}.blur()")
            time.sleep(3)
            adb("logcat", "-c")
            page.tap(element)
            time.sleep(5)
            again = adb("logcat", "-d", "-s", "UpspaAutofill:I", "UpspaStructure:I")
            result[kind] += f"; tip {'closed' if closed else 'not found'}, second tap " + verdict(again)
        page.js(f"{element}.blur()")
        time.sleep(1)
    return result


def button(pattern):
    return ("[...document.querySelectorAll('button,[role=button],a')]"
            f".find(b => /{pattern}/i.test((b.innerText||'').trim()))")


def check_once_more(url):
    """Retry a page once if Chrome or the script failed. A block or CAPTCHA is not retried."""
    try:
        return check(url)
    except Exception as error:
        time.sleep(5)
        found = check(url)
        found["retried_after"] = f"{type(error).__name__}: {error}"[:120]
        return found


def check(url):
    STRUCTURES.clear()
    target = open_page(url)
    page = Page(target["webSocketDebuggerUrl"])
    try:
        # A cookie banner can cover the form. Choose the option that shares least.
        if page.tap(button(COOKIE_BUTTON)):
            time.sleep(2)
        dump = page.js(DUMP)
        dump["upspa"] = "stopped at challenge" if dump["challenge"] else probe(page, dump)
        has_form = any(f["shown"] and f["type"] in ("email", "password", "text", "tel") for f in dump["fields"])
        if not dump["challenge"] and not has_form:
            if page.tap(button(EMAIL_BUTTON)):
                time.sleep(6)
                after = page.js(DUMP)
                after["upspa"] = "stopped at challenge" if after["challenge"] else probe(page, after)
                dump["after_email_button"] = after
        dump["android_structure"] = dict(STRUCTURES)
        return dump
    finally:
        page.ws.close()
        try:
            urllib.request.urlopen(f"http://127.0.0.1:{PORT}/json/close/{target['id']}", timeout=10).read()
        except OSError:
            pass


def compact(flow):
    """Drop empty values and CSRF-style hidden inputs so a report fits in one GitHub notice."""
    if not isinstance(flow, dict) or "fields" not in flow:
        return flow
    small = {k: v for k, v in flow.items() if k not in ("fields", "frames", "after_email_button", "android_structure") and v not in (None, [], 0, False)}
    small["fields"] = [{k: v for k, v in f.items() if v not in (None, False, "")} for f in flow["fields"] if f["type"] != "hidden"][:16]
    small["frames"] = sorted({f["host"] + ("" if f["shown"] else " (hidden)") for f in flow["frames"] if f["host"]})[:8]
    if "after_email_button" in flow:
        small["after_email_button"] = compact(flow["after_email_button"])
    return small


def annotate(title, data):
    text = json.dumps(data, separators=(",", ":"), ensure_ascii=False)
    while isinstance(data, list) and len(text.encode()) > 3900:
        data = data[:-1]
        text = json.dumps(data, separators=(",", ":"), ensure_ascii=False)
    print(f"::notice title={title}::" + text.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A"), flush=True)


def main(out):
    report = {"setup": {}, "sites": {}}
    try:
        setup(report["setup"])
    except Exception as error:
        report["setup"]["error"] = str(error)[:300]
    for site, urls in SITES.items():
        report["sites"][site] = {}
        for flow, url in zip(("signup", "signin"), urls):
            try:
                report["sites"][site][flow] = check_once_more(url)
            except Exception as error:
                report["sites"][site][flow] = {"error": f"{type(error).__name__}: {error}"[:300]}
            pathlib.Path(out).write_text(json.dumps(report, indent=1, ensure_ascii=False))
    pathlib.Path(out).write_text(json.dumps(report, indent=1, ensure_ascii=False))


if __name__ == "__main__":
    if sys.argv[1] == "--annotate":
        data = json.loads(pathlib.Path(sys.argv[2]).read_text())
        # GitHub keeps ten notices per step, so setup and sites are printed by separate steps.
        if sys.argv[3].startswith("structure-"):
            flow = sys.argv[3].removeprefix("structure-")
            for name, flows in data["sites"].items():
                found = flows.get(flow, {}).get("android_structure") or {}
                # One request is enough: both fields of a form are reported together.
                lines = next((found[k] for k in ("password", "identifier") if k in found), [])
                if lines:
                    annotate(f"{name} {sys.argv[3]}", [re.sub(r" scheme=https| enabled=true| important=0", "", line) for line in lines][:34])
        elif sys.argv[3] == "setup":
            annotate("setup", data["setup"])
        else:
            for name, flows in data["sites"].items():
                annotate(f"{name} {sys.argv[3]}", compact(flows.get(sys.argv[3], {})))
    else:
        main(sys.argv[1])
