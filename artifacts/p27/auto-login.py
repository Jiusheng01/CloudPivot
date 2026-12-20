# -*- coding: utf-8 -*-
"""自动化登录（阶段二十七 §4.2）：与正常用户登录流程一致的表单填写+点击。
凭据经环境变量 CP_CRED 传入（占位符由系统填充），脚本不打印凭据，仅输出状态布尔值。
用法: python auto-login.mjs.py  (需先 adb forward tcp:9223)
"""
import json, os, socket, base64, struct, urllib.request, sys, time

PORT = 9223
cred = os.environ.get("CP_CRED", "")
if not cred:
    print(json.dumps({"error": "CP_CRED not provided"}))
    sys.exit(2)

# 解析账号/密码（支持 "user pass" / "user:pass" / "user/pass" / "user|pass"）
sep = None
for s in [" ", ":", "/", "|"]:
    if s in cred:
        sep = s
        break
if sep:
    user, pwd = cred.split(sep, 1)
else:
    # 无法区分时：整体作为账号，密码为空 → 将失败，不猜测
    user, pwd = cred, ""

def esc(s):
    return s.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n")

targets = json.loads(urllib.request.urlopen(f"http://127.0.0.1:{PORT}/json/list").read().decode())
page = next(t for t in targets if t["type"] == "page")
path = page["webSocketDebuggerUrl"].split(f"127.0.0.1:{PORT}", 1)[1]
sock = socket.create_connection(("127.0.0.1", PORT), timeout=15)
key = base64.b64encode(b"autologin27channel").decode()
sock.sendall((f"GET {path} HTTP/1.1\r\nHost: 127.0.0.1:{PORT}\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n\r\n").encode())
resp = b""
while b"\r\n\r\n" not in resp:
    resp += sock.recv(4096)

frame_id = 0
def send_cmd(method, params=None):
    global frame_id
    frame_id += 1
    payload = json.dumps({"id": frame_id, "method": method, "params": params or {}}).encode()
    header = bytearray([0x81]); n = len(payload); mask = os.urandom(4)
    if n < 126: header.append(0x80 | n)
    elif n < 65536: header.append(0x80 | 126); header.extend(struct.pack(">H", n))
    else: header.append(0x80 | 127); header.extend(struct.pack(">Q", n))
    header.extend(mask)
    sock.sendall(bytes(header) + bytes(b ^ mask[i % 4] for i, b in enumerate(payload)))
    return frame_id

def recv_frame():
    hdr = sock.recv(2)
    length = hdr[1] & 0x7F
    if length == 126: length = struct.unpack(">H", sock.recv(2))[0]
    elif length == 127: length = struct.unpack(">Q", sock.recv(8))[0]
    data = b""
    while len(data) < length:
        chunk = sock.recv(length - len(data))
        if not chunk: raise EOFError
        data += chunk
    return json.loads(data.decode())

def eval_once(expr, timeout=15):
    eid = send_cmd("Runtime.evaluate", {"expression": expr, "returnByValue": True, "awaitPromise": True})
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            msg = recv_frame()
        except socket.timeout:
            continue
        if msg.get("id") == eid:
            r = msg.get("result", {})
            if "exceptionDetails" in r:
                return {"__error": str(r["exceptionDetails"].get("text"))[:150]}
            return r.get("result", {}).get("value")
    return {"__error": "timeout"}

# 1) 填写账号与密码（触发 input/change 事件，复用 H5 既有校验逻辑，与原生输入 shim 行为一致）
fill = """(function(u, p){
  const inputs = document.querySelectorAll('input');
  if (inputs.length < 2) return {ok:false, reason:'inputs<2'};
  function setVal(el, v){
    const proto = el instanceof HTMLInputElement ? HTMLInputElement.prototype : HTMLTextAreaElement.prototype;
    const setter = Object.getOwnPropertyDescriptor(proto, 'value').set;
    setter.call(el, v);
    el.dispatchEvent(new Event('input', {bubbles:true}));
    el.dispatchEvent(new Event('change', {bubbles:true}));
  }
  setVal(inputs[0], u);
  setVal(inputs[1], p);
  return {ok:true, uLen: inputs[0].value.length, pLen: inputs[1].value.length};
})('%s', '%s')""" % (esc(user), esc(pwd))

r1 = eval_once(fill)
out = {"fill": r1}
if not (isinstance(r1, dict) and r1.get("ok")):
    out["result"] = "FILL_FAILED"
    print(json.dumps(out, ensure_ascii=False))
    sys.exit(1)

# 2) 点击登录按钮（原生 click，与用户点击一致）
r2 = eval_once("""(function(){
  const btn = document.querySelector('.login-account-button') ||
              Array.from(document.querySelectorAll('button')).find(b => (b.innerText||'').includes('登'));
  if (!btn) return {ok:false, reason:'no button'};
  btn.click();
  return {ok:true, cls: (btn.className||'').slice(0,30)};
})()""")
out["click"] = r2

# 3) 等待登录完成（最多 45s），仅检查 token 存在性（不输出值）
ok = False
for i in range(15):
    time.sleep(3)
    tok = eval_once("localStorage.getItem('token') !== null", timeout=8)
    if tok is True:
        ok = True
        break
out["tokenPresent"] = ok

# 4) 会话有效性以 info_login errcode=0 为准（红线 #4；页面内 fetch，与 H5 同源同凭据）
if ok:
    check = eval_once("""(function(){
      return fetch('/api/api/organization/user/info_login', {credentials:'include'})
        .then(r => r.json())
        .then(j => ({errcode: j.errcode, admin: j.data ? j.data.admin : null, nameLen: j.data && j.data.name ? j.data.name.length : 0}))
        .catch(e => ({__error: String(e).slice(0,100)}));
    })()""", timeout=20)
    out["info_login"] = check
    out["sessionValid"] = isinstance(check, dict) and check.get("errcode") == 0

out["result"] = "LOGIN_OK" if out.get("sessionValid") else ("TOKEN_ONLY" if ok else "LOGIN_FAILED")
print(json.dumps(out, ensure_ascii=False))
