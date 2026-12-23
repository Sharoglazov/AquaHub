import os, subprocess, sys, time, socket
from pathlib import Path
root = Path(__file__).resolve().parents[2]
data = Path(os.environ["LOCALAPPDATA"]) / "AquaHub"
data.mkdir(exist_ok=True)
os.chdir(data)
os.environ.update(PYTHONDONTWRITEBYTECODE="1", PYTHONUTF8="1", AQUA_BROKER_HOST="127.0.0.1")
with socket.create_connection(("127.0.0.1",1883),timeout=3): pass
with socket.socket() as sock: sock.bind(("127.0.0.1",8000))
children = []
try:
    for args in [["-m","uvicorn","app.main:app","--app-dir",str(root/"backend"),"--host","127.0.0.1","--port","8000"],[str(root/"firmware"/"agent.py")]]:
        children.append(subprocess.Popen([sys.executable,*args]))
    while all(p.poll() is None for p in children): time.sleep(1)
except KeyboardInterrupt:
    pass
finally:
    for p in children:
        if p.poll() is None: p.terminate()
    for p in children: p.wait()
