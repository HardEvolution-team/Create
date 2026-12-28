"""All server tests, three at a time: all_tests.py [name ...]. The whole output of each is in run/test_<name>.txt"""
import os, subprocess, sys, time
from concurrent.futures import ThreadPoolExecutor
T = os.path.dirname(os.path.abspath(__file__)); RUN = os.path.join(os.path.dirname(T), 'run')
names = sys.argv[1:] or ['kinetics', 'contraption', 'worker', 'steam', 'fluid', 'filter', 'redstone', 'decor', 'equipment', 'player trains', 'player packages', 'player schematics', 'player newer', 'player sweep']
def one(a):
    i, n = a; time.sleep(8 * (i % 3) if i < 3 else 0); t = time.time(); out = os.path.join(RUN, f'test_{n.replace(" ", "_")}.txt')
    with open(out, 'w', encoding='utf8') as f: r = subprocess.run([sys.executable, os.path.join(T, n.split()[0] + '_test.py'), *n.split()[1:]], stdout=f, stderr=subprocess.STDOUT, env={**os.environ, 'LANE': chr(97 + i) + '_', 'PYTHONIOENCODING': 'utf8'}).returncode
    l = open(out, encoding='utf8').read().splitlines()
    print(f'{n}: exit {r}, {sum(x.startswith("ok") for x in l)} ok, {time.time() - t:.0f} s', *[x for x in l if x.startswith(('FAIL', 'Trace', 'server '))], sep='\n  ', flush=True)
    return r != 0
# writes the mappings that every server reads (srg2mcp.jar): once, before them; no client and no build meanwhile
subprocess.run([os.path.join(os.path.dirname(T), 'gradlew.bat'), 'classes', 'preRunServer', '-q', '--offline'], cwd=os.path.dirname(T), check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
with ThreadPoolExecutor(3) as p: bad = sum(p.map(one, enumerate(names)))
print('tests with failures:', bad); sys.exit(bad > 0)
