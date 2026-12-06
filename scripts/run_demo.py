"""Record and verify D01-D11 on a dedicated emulator. Requires installed debug/test APKs.

Example: python scripts/run_demo.py --adb /path/to/adb --serial emulator-5554 --reset-demo-data
WARNING: --reset-demo-data clears ONLY Questling on the selected emulator.
"""
import argparse,subprocess,time,re,json
from pathlib import Path

p=argparse.ArgumentParser();p.add_argument('--adb',default='adb');p.add_argument('--serial',default='emulator-5554')
p.add_argument('--reset-demo-data',action='store_true');args=p.parse_args()
if not args.serial.startswith('emulator-'):p.error('Use a dedicated emulator, not a personal physical device.')
if not args.reset_demo_data:p.error('This demo needs an empty journal. Explicitly pass --reset-demo-data on a dedicated emulator.')
root=Path(__file__).resolve().parents[1];out=root/'evidence';out.mkdir(exist_ok=True)
base=[args.adb,'-s',args.serial];pkg='edu.wichita.questling'
def adb(*items):
    r=subprocess.run(base+list(items),capture_output=True,text=True,encoding='utf-8',errors='replace',check=True)
    return r.stdout
def run_case(method):
    result=adb('shell','am','instrument','-w','-r','-e','class',f'{pkg}.DemoTest#{method}',pkg+'.test/androidx.test.runner.AndroidJUnitRunner')
    (out/(method+'.txt')).write_text(result,encoding='utf-8')
    print(result,flush=True)
    if 'OK (1 test)' not in result:raise RuntimeError('UI test failed: '+method)

adb('shell','pm','clear',pkg)
adb('logcat','-c')
adb('shell','cmd','statusbar','collapse')
adb('shell','settings','put','system','show_touches','1')
adb('shell','am','start','-n',pkg+'/.MainActivity');time.sleep(2)
started=time.time()
record=subprocess.Popen(base+['shell','screenrecord','--size','720x1520','--bit-rate','2000000','--time-limit','180','/sdcard/questling-demo.mp4'],stdout=subprocess.PIPE,stderr=subprocess.PIPE)
success=False
try:
    run_case('walkthroughD01ToD09')
    adb('shell','am','force-stop',pkg)
    print('Host force-stopped Questling; testing persistence in a fresh process.',flush=True)
    time.sleep(2)
    run_case('resumeD10ToD11')
    success=True
finally:
    adb('shell','pkill','-2','screenrecord')
    try:record.wait(timeout=15)
    except subprocess.TimeoutExpired:record.terminate()
    adb('pull','/sdcard/questling-demo.mp4',str(out/'Questling_Demo_Raw.mp4'))
    log=adb('logcat','-d','-v','epoch','-s','QuestlingDemo:I','*:S')
    (out/'demo-steps.log').write_text(log,encoding='utf-8')
    (out/'recording.json').write_text(json.dumps({'started':started,'seconds':time.time()-started,'passed':success},indent=2))
    adb('shell','settings','put','system','show_touches','0')
print('Recorded demo; all D01-D11 assertions passed.',flush=True)
