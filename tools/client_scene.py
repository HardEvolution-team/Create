"""Runs a ShotBot scene in the dev client (sound off, own world) and leaves the client clean. client_scene.py scene4.txt; more arguments go to Gradle (scene_jei.txt -Pjei)"""
import os, re, shutil, subprocess, sys, threading, time
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
C = os.path.join(R, 'run', 'client'); OFF = os.path.join(C, '_autotest_off'); WORLD = 'create_autotest'
o = os.path.join(C, 'options.txt'); t = open(o, encoding='utf8').read(); mute = 'soundCategory_master:0.0'
new = re.sub(r'soundCategory_master:.*', mute, t) if 'soundCategory_master' in t else t + mute + '\n'
if new != t: open(o, 'w', encoding='utf8').write(new)
shutil.rmtree(os.path.join(C, 'saves', WORLD), ignore_errors=True)
def functions():
    """into the world once the game has made it; the scene calls /reload"""
    w = os.path.join(C, 'saves', WORLD)
    for _ in range(1200):
        if os.path.exists(os.path.join(w, 'level.dat')): break
        time.sleep(.2)
    else: return
    shutil.copytree(os.path.join(R, 'tools', 'functions'), os.path.join(w, 'data', 'functions'), dirs_exist_ok=True)
if '/function ' in open(os.path.join(R, 'tools', sys.argv[1]), encoding='utf8').read(): threading.Thread(target=functions, daemon=True).start()
jar = next(f for f in os.listdir(OFF) if f.startswith('shotbot'))
shutil.copy(os.path.join(OFF, jar), os.path.join(C, 'mods', jar))
probe = os.path.join(R, 'tools', 'probe', 'createprobe.jar')
if '/probe ' in open(os.path.join(R, 'tools', sys.argv[1]), encoding='utf8').read(): shutil.copy(probe, os.path.join(C, 'mods'))
shutil.copy(os.path.join(R, 'tools', sys.argv[1]), os.path.join(C, 'shots.txt'))
try:
    with open(os.path.join(R, 'run', 'client.log'), 'w') as log:
        subprocess.run([os.path.join(R, 'gradlew.bat'), 'runClient', '--console=plain', '-PmcpBridge=off', *sys.argv[2:], f'-Pextra_jvm_args=-Dshotbot.world={WORLD}'], cwd=R, stdout=log, stderr=subprocess.STDOUT, timeout=280)
except subprocess.TimeoutExpired: print('timed out')
finally:
    for p in filter(os.path.exists, (os.path.join(C, 'mods', jar), os.path.join(C, 'mods', 'createprobe.jar'), os.path.join(C, 'shots.txt'))):
        try: os.remove(p)
        except OSError as e: print('left behind:', e)
    shutil.rmtree(os.path.join(C, 'saves', WORLD), ignore_errors=True)
for l in open(os.path.join(R, 'run', 'client.log'), encoding='utf8', errors='replace'):
    if re.search(r'\[CHAT\]|== |missing|STAT|Cannot load|Exception|ERROR.*create|Unable to resolve', l) and not re.search(r'blocks filled|Block placed|Given \[|Cleared the inv|Replaced slot|missing mods|upward reference|missing certificate|signature data|patch set|jar file|Teleported|gamerule|game mode', l): print(l.rstrip()[:260])
