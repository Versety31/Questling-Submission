"""Add captions from the actual test-step timestamps to an emulator recording.
Usage: python scripts/caption_demo.py --ffmpeg /path/to/ffmpeg
"""
import argparse,json,re,subprocess
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--ffmpeg',default='ffmpeg');args=p.parse_args()
out=Path(__file__).resolve().parents[1]/'evidence'
info=json.loads((out/'recording.json').read_text());assert info['passed']
events=[]
for line in (out/'demo-steps.log').read_text().splitlines():
    m=re.search(r'^\s*(\d+\.\d+).*QuestlingDemo: (.*)$',line)
    if m:events.append((max(0,float(m[1])-info['started']),m[2]))
def stamp(n):
    h=int(n//3600);m=int(n//60)%60;s=n%60
    return f'{h}:{m:02d}:{s:05.2f}'
head='''[Script Info]
ScriptType: v4.00+
PlayResX: 720
PlayResY: 1630
WrapStyle: 0

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: Default,Arial,24,&H00FFFFFF,&H00FFFFFF,&H00302740,&H00302740,-1,0,0,0,100,100,0,0,1,0,0,8,25,25,20,1

[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
'''
lines=[head]
events.insert(0,(0,'Questling - Check-in 3 | Pascal Mukomene'))
for i,(start,label) in enumerate(events):
    end=events[i+1][0] if i+1<len(events) else info['seconds']
    lines.append(f'Dialogue: 0,{stamp(start)},{stamp(end)},Default,,0,0,0,,{label}\n')
(out/'demo.ass').write_text(''.join(lines),encoding='utf-8')
cmd=[str(Path(args.ffmpeg).resolve()),'-y','-hide_banner','-loglevel','warning','-i','Questling_Demo_Raw.mp4','-map','0:v:0',
     '-vf','pad=iw:ih+110:0:110:color=0x302740,ass=demo.ass','-r','24','-c:v','libx264','-preset','fast','-crf','22',
     '-pix_fmt','yuv420p','-movflags','+faststart','Questling_Demo.mp4']
subprocess.run(cmd,cwd=out,check=True)
print('Captioned demo saved:',out/'Questling_Demo.mp4')
