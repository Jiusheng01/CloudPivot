# -*- coding: utf-8 -*-
"""F-03 滚动性能合成测试（仅 Debug 内部验证）。
在模拟器 WebView 中加载本地合成页面（file://），连续滚动并用 gfxinfo 采集帧统计。
对比口径：同一页面、同一滚动参数、同 GPU（swiftshader_indirect）。
输出: artifacts/testing/p1/f03-synth-<rows>.json
"""
import json, os, socket, base64, struct, urllib.request, time, subprocess, sys

ADB = r"D:/android-dev/sdk/platform-tools/adb.exe"
SERIAL = "emulator-5554"
OUT_DIR = r"D:/AndroidProjects/cloudpivot-mobile-app/artifacts/testing/p1"
PAGE = r"D:/AndroidProjects/cloudpivot-mobile-app/artifacts/testing/f03-scroll-page.html"

def adb(*args, timeout=30):
    return subprocess.run([ADB, "-s", SERIAL] + list(args), capture_output=True, text=True, timeout=timeout)

def push_page():
    # file:// 需要推到设备本地
    pass

def cdp_eval(expr, port=9224, timeout=15):
    targets = json.loads(urllib.request.urlopen(f"http://127.0.0.1:{port}/json/list").read().decode())
    page = next(t for t in targets if t["type"] == "page")
    path = page["webSocketDebuggerUrl"].split(f"127.0.0.1:{port}", 1)[1]
    sock = socket.create_connection(("127.0.0.1", port), timeout=timeout)
    key = base64.b64encode(os.urandom(16)).decode()
    sock.sendall((f"GET {path} HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n\r\n").encode())
    resp = b""
    while b"\r\n\r\n" not in resp:
        resp += sock.recv(4096)
    fid = 0
    payload = json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}).encode()
    header = bytearray([0x81]); n = len(payload); mask = os.urandom(4)
    if n < 126: header.append(0x80 | n)
    elif n < 65536: header.append(0x80 | 126); header.extend(struct.pack(">H", n))
    else: header.append(0x80 | 127); header.extend(struct.pack(">Q", n))
    header.extend(mask)
    sock.sendall(bytes(header) + bytes(b ^ mask[i % 4] for i, b in enumerate(payload)))
    deadline = time.time() + timeout
    while time.time() < deadline:
        hdr = sock.recv(2)
        length = hdr[1] & 0x7F
        if length == 126: length = struct.unpack(">H", sock.recv(2))[0]
        elif length == 127: length = struct.unpack(">Q", sock.recv(8))[0]
        data = b""
        while len(data) < length:
            data += sock.recv(length - len(data))
        msg = json.loads(data.decode())
        if msg.get("id") == 1:
            sock.close()
            return msg.get("result", {}).get("result", {}).get("value")
    sock.close()
    return None

def run_case(rows):
    # 加载目标页面
    adb("shell", "am", "force-stop", "com.quanlian.office.debug")
    time.sleep(1)
    adb("shell", "monkey", "-p", "com.quanlian.office.debug", "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(12)
    pid = adb("shell", "pidof", "com.quanlian.office.debug").stdout.strip()
    if not pid:
        return {"rows": rows, "error": "app not running"}
    adb("forward", f"tcp:9224", f"localabstract:webview_devtools_remote_{pid}")
    time.sleep(1)
    r = cdp_eval(f"window.location.href='http://127.0.0.1:8090/f03-scroll-page.html?rows={rows}'; 'ok'", port=9224)
    time.sleep(4)

    # 重置 gfxinfo 并开始连续滚动（5 组，每组 6 次滑动）
    adb("shell", "dumpsys", "gfxinfo", "com.quanlian.office.debug", "reset")
    for g in range(5):
        for s in range(6):
            adb("shell", "input", "swipe", "360", "1100", "360", "300", "300")
            time.sleep(0.35)
        for s in range(6):  # 回滚
            adb("shell", "input", "swipe", "360", "400", "360", "1000", "300")
            time.sleep(0.35)
    time.sleep(2)
    gfx = adb("shell", "dumpsys", "gfxinfo", "com.quanlian.office.debug")
    stats = {}
    for line in gfx.stdout.splitlines():
        if "Total frames rendered" in line:
            stats["totalFrames"] = int(line.split(":")[1].strip().split()[0])
        if "Janky frames" in line and "percentile" not in line:
            try:
                stats["jankyFrames"] = int(line.split(":")[1].strip().split()[0])
            except Exception:
                stats["jankyRaw"] = line.strip()[:80]
        for p in ("90th", "95th", "99th"):
            if f"{p} percentile" in line:
                try:
                    stats[f"p{p[:-2]}ms"] = int(line.split(":")[1].strip().split()[0])
                except Exception:
                    pass
    mem = adb("shell", "dumpsys", "meminfo", "com.quanlian.office.debug", "-d")
    for line in mem.stdout.splitlines():
        if "TOTAL PSS" in line or (line.strip().startswith("TOTAL") and "PSS" not in line):
            parts = line.split()
            if len(parts) >= 2:
                try:
                    stats["totalPssKb"] = int(parts[1])
                except Exception:
                    pass
                break
    return {"rows": rows, "url": f"http://127.0.0.1:8090/f03-scroll-page.html?rows={rows}", "gfx": stats}

def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    push_page()
    results = []
    for rows in (100, 500, 1000):
        try:
            results.append(run_case(rows))
        except Exception as e:
            results.append({"rows": rows, "error": str(e)[:200]})
    out = os.path.join(OUT_DIR, f"f03-synth-{time.strftime('%Y%m%d-%H%M%S')}.json")
    with open(out, "w", encoding="utf-8") as f:
        json.dump({"run_at": time.strftime('%Y-%m-%dT%H:%M:%S'), "device": SERIAL, "gpu": "swiftshader_indirect",
                   "note": "synthetic scroll test; NOT real business list; emulator env", "results": results}, f, ensure_ascii=False, indent=1)
    print("saved:", out)
    print(json.dumps(results, ensure_ascii=False, indent=1))

if __name__ == "__main__":
    main()
