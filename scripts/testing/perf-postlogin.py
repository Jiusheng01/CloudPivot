#!/usr/bin/env python3
"""Post-login performance measurement for the ORIGINAL v0.3.0 release build.

Method: uiautomator dump polling (WebView text nodes are exposed to
accessibility, verified manually). Each dump round-trip is ~2.7s on the
software-rendered emulator, so timings have ~1 dump of detection lag;
the SAME method must be used before/after any P1 change.

Measures (logged-in state must already exist; this script never types
credentials and never writes page text to disk, only timestamps and
boolean matched flags):
  A. cold start -> Home interactive ("To-do Task" visible)
  B. tab switches: Home->Apps, Home->Workflow Center, Workflow Center->Home
  C. Apps -> app detail open, detail -> back to list
Data written: JSON with raw per-round values + summary (min/median/p90/max).
"""
import argparse
import json
import math
import os
import re
import statistics
import subprocess
import sys
import time

ADB = r"D:\android-dev\sdk\platform-tools\adb.exe"
SERIAL = "emulator-5554"
PKG = "com.quanlian.office"
ACTIVITY = PKG + "/com.quanlian.office.SplashActivity"

# 720x1600 @320dpi coordinates (verified via screenshots)
XY_HOME = (87, 1505)
XY_WORKFLOW = (287, 1505)
XY_APPS = (456, 1505)
XY_APP_ICON = (105, 450)
XY_HEADER_BACK = (59, 110)


def sh(args, timeout=40):
    p = subprocess.run([ADB, "-s", SERIAL] + args, capture_output=True, timeout=timeout)
    return p.stdout.decode("utf-8", "replace")


def dump():
    """Dump current UI hierarchy. The old file is deleted first: a failed
    uiautomator dump (e.g. while the UI is busy) must NOT let us read a
    stale hierarchy from a previous screen and report a bogus early match."""
    try:
        out = sh(["shell", "rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; cat /sdcard/ui.xml 2>/dev/null"], timeout=30)
        if "<hierarchy" in out:
            return out
    except Exception:
        pass
    return ""


def tap(x, y):
    sh(["shell", "input", "tap", str(x), str(y)])


def wait_for(pred, deadline_s):
    """Poll dump() until pred(text) is true. Returns elapsed seconds or None."""
    t0 = time.time()
    while True:
        text = dump()
        if text and pred(text):
            return round(time.time() - t0, 3)
        if time.time() - t0 > deadline_s:
            return None


def has(home_text, needle):
    return needle in home_text


def is_home(t):
    return "To-do Task" in t and "My Favorites" in t


def is_apps_list(t):
    return "默认" in t and "机械租赁项目管理" in t


def is_detail(t):
    return "默认" not in t and "机械租赁项目管理" in t and "Search" in t


def is_workflow(t):
    return "No result" in t or "Paused" in t


def summarize(nums):
    vals = [v for v in nums if isinstance(v, (int, float))]
    if not vals:
        return {"n": 0}
    s = sorted(vals)
    n = len(s)
    p90 = s[min(n - 1, max(0, math.ceil(0.9 * n) - 1))]
    return {
        "n": n,
        "min": round(s[0], 3),
        "median": round(statistics.median(s), 3),
        "p90": round(p90, 3),
        "max": round(s[-1], 3),
    }


def ensure_home():
    """Return the app to Home tab (used for recovery between rounds)."""
    t = wait_for(is_home, 20)
    if t is not None:
        return True
    tap(*XY_HOME)
    return wait_for(is_home, 40) is not None


def measure_interact(rounds, log, on_round=None):
    data = {"apps_from_home": [], "detail_open": [], "detail_back": [], "workflow_from_home": [], "home_from_workflow": []}
    for i in range(rounds):
        if not ensure_home():
            log("round %d: could not reach Home; aborting interact" % i)
            break
        rec = {}
        # Home -> Apps
        t0 = time.time()
        tap(*XY_APPS)
        r = wait_for(is_apps_list, 45)
        rec["apps_from_home"] = r
        # Apps -> app detail
        tap(*XY_APP_ICON)
        r = wait_for(is_detail, 45)
        rec["detail_open"] = r
        # detail -> back arrow -> list
        tap(*XY_HEADER_BACK)
        r = wait_for(is_apps_list, 45)
        rec["detail_back"] = r
        # Apps list -> Workflow Center tab (header present on any tab)
        tap(*XY_WORKFLOW)
        r = wait_for(is_workflow, 45)
        rec["workflow_from_home"] = r
        # Workflow Center -> Home tab
        tap(*XY_HOME)
        r = wait_for(is_home, 45)
        rec["home_from_workflow"] = r
        for k in data:
            data[k].append(rec.get(k))
        log("interact round %d: %s" % (i + 1, json.dumps(rec)))
        if on_round:
            on_round(data)
    return data


def measure_cold(rounds, log, on_round=None):
    rows = []
    for i in range(rounds):
        sh(["shell", "am", "force-stop", PKG], timeout=20)
        time.sleep(2.5)
        t0 = time.time()
        out = sh(["shell", "am", "start", "-W", "-n", ACTIVITY], timeout=90)
        am_block = round(time.time() - t0, 3)
        m_tt = re.search(r"TotalTime:\s*(\d+)", out)
        m_wt = re.search(r"WaitTime:\s*(\d+)", out)
        home_ready = wait_for(is_home, 120)
        total_to_home = round(time.time() - t0, 3) if home_ready is not None else None
        row = {
            "am_total_ms": int(m_tt.group(1)) if m_tt else None,
            "am_wait_ms": int(m_wt.group(1)) if m_wt else None,
            "am_start_cmd_s": am_block,
            "home_interactive_s": total_to_home,
        }
        rows.append(row)
        log("cold round %d: %s" % (i + 1, json.dumps(row)))
        if on_round:
            on_round(rows)
        time.sleep(1.5)
    return rows


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--repeats", type=int, default=10)
    ap.add_argument("--mode", choices=["interact", "cold", "all"], default="all")
    ap.add_argument("--out", required=True)
    ap.add_argument("--label", default="postlogin")
    args = ap.parse_args()

    def log(msg):
        print(msg, flush=True)

    result = {"label": args.label, "serial": SERIAL, "package": PKG, "repeats": args.repeats,
              "started": time.strftime("%Y-%m-%d %H:%M:%S"), "method": "uiautomator dump polling (stale-file guarded)"}

    def save():
        os.makedirs(os.path.dirname(args.out), exist_ok=True)
        tmp = args.out + ".tmp"
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump(result, f, ensure_ascii=False, indent=2)
        os.replace(tmp, args.out)

    if args.mode in ("interact", "all"):
        def on_interact(d):
            result["interact"] = {"raw": d, "summary": {k: summarize(v) for k, v in d.items()}}
            save()
        d = measure_interact(args.repeats, log, on_interact)
        result["interact"] = {"raw": d, "summary": {k: summarize(v) for k, v in d.items()}}
    if args.mode in ("cold", "all"):
        def on_cold(rows):
            result["cold"] = {
                "raw": rows,
                "summary": {
                    "am_total_ms": summarize([r["am_total_ms"] for r in rows]),
                    "am_wait_ms": summarize([r["am_wait_ms"] for r in rows]),
                    "home_interactive_s": summarize([r["home_interactive_s"] for r in rows]),
                },
            }
            save()
        rows = measure_cold(args.repeats, log, on_cold)
        result["cold"] = {
            "raw": rows,
            "summary": {
                "am_total_ms": summarize([r["am_total_ms"] for r in rows]),
                "am_wait_ms": summarize([r["am_wait_ms"] for r in rows]),
                "home_interactive_s": summarize([r["home_interactive_s"] for r in rows]),
            },
        }
    result["finished"] = time.strftime("%Y-%m-%d %H:%M:%S")
    save()
    log("saved " + args.out)
    return 0


if __name__ == "__main__":
    sys.exit(main())
