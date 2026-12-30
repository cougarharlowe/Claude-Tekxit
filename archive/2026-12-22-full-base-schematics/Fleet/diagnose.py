"""Offline inspection of Tekxit-update lane records. Never writes a task, flag, command or state file."""
import argparse, json, re, sys, datetime as dt, statistics, collections
from pathlib import Path
def read(p):
    try:return p.read_text(encoding='utf-8-sig',errors='replace').strip()
    except FileNotFoundError:return ''
def date(p):
    return dt.datetime.fromtimestamp(p.stat().st_mtime).isoformat(timespec='seconds') if p.exists() else 'missing'
def inspect(root):
    f=root/'homebrew/turtle-tasks/fleet'
    c=root/'Tekxit-3.14-Pi-custom/world/computer'
    if not (f/'rolling.py').is_file() or not (c/'0').is_dir():raise SystemExit('Supply --project with the Tekxit-update directory')
    print('Fleet records read at',dt.datetime.now().isoformat(timespec='seconds'),'local time')
    print('Controller status file',date(f/'lane_status.json'),'| STOP present',(f/'STOP').exists())
    print('The timestamps below are observations of saved files. A file alone cannot establish liveness.')
    print('Static route mask',date(f/'lanes.npz'))
    p=c/'0/me-stock.txt'
    print('Cached inventory',date(p))
    for key in ['quark:basalt@1','quark:basalt@0']:
        m=re.search(r'^'+re.escape(key)+r'\s+(\d+)',read(p),re.M)
        print(' ',key,m[1] if m else 'absent or unknown')
    print()
    log=read(f/'rolling.stdout')
    empty=collections.Counter(re.findall(r'No new long section for \d+ stock (\S+)',log))
    print('Empty planner messages by reported stock',dict(empty))
    print('Logged ME-unavailable fallback count',log.count('ME unavailable'))
    orders=[];durations=[];queued=blank=bad=0;stops=[]
    for mf in sorted(f.glob('path*/jobs.json')):
        try:jobs=json.loads(read(mf))
        except ValueError:bad+=1;continue
        if not jobs:blank+=1;continue
        events={}
        for row in read(mf.parent/'traffic.jsonl').splitlines():
            try:
                e=json.loads(row)
                if 'order' in e:events[e['id']]=e
            except (KeyError,ValueError):bad+=1
        for j in jobs:
            i=j['id'];key=j['job'];e=events.get(i,{})
            try:
                ack=json.loads(e['order'].split(' ok ',1)[1])
                ok=ack.get('sent') is True and ack.get('to')==i and ack.get('task')==key
            except (ValueError,KeyError,IndexError,AttributeError):ok=False
            if not ok:
                if (mf.parent/(key+'.lua.pending')).exists() or (c/'0/tasks'/(key+'.lua')).exists():queued+=1
                continue
            orders.append(j)
            if 't' in e:durations.append(e['t'])
            rows=read(c/str(i)/'tasks'/(key+'.log')).splitlines()
            if rows and 'stopped:' in rows[-1].lower():stops.append((i,key,rows[-1]))
    print('Empty manifests',blank,'| malformed records',bad,'| uncertain deliveries',queued)
    print('Matching hub acknowledgements',len(orders),'| evidence of relay only')
    for fill in [0,1]:
        tasks=[j for j in orders if j['fill']==fill]
        pts=[tuple(p) for j in tasks for p in j['cells']]
        print('Basalt' if fill else 'Stone',len(tasks),'orders,',len(set(pts)),'distinct targets,',len(pts)-len(set(pts)),'duplicates')
    if len(durations)>1:
        a=sorted(durations)
        times=[b-a for a,b in zip(a,a[1:])]
        print('Median interval between hub records %.1f s, minimum %.1f s'%(statistics.median(times),min(times)))
    print('Recorded original stops')
    for i,key,line in stops:
        print(' ',key,line[:145])
        if key=='path01t'+str(i):
            rec=read(c/str(i)/'tasks'/('pass01t%d.log'%i)).splitlines()
            if rec:print('  recovery',rec[-1][:145])
    print()
    print('ID  home     fuel     last recorded job           final log   no-dig')
    docked=0
    for i in range(1,21):
        d=c/str(i)
        home=read(d/'home.txt').split();w=read(d/'where.txt').split()
        fixed=len(w)==6 and len(home)>=3
        at='unknown' if not fixed else 'yes' if w[:3]==home[:3] else 'away'
        docked+=at=='yes'
        name=w[4] if len(w)>=5 and re.fullmatch(r'[a-zA-Z0-9_.-]+',w[4]) else '?'
        rows=read(d/'tasks'/(name+'.log')).splitlines()
        final=rows[-1].lower() if rows else ''
        st='stopped' if 'stopped:' in final else 'finished' if 'finished:' in final else 'unknown'
        print('%02d  %-8s %-8s %-27s %-11s %s'%(i,at,w[5] if len(w)>=6 else '?',name,st,(d/'nodig.flag').exists()))
    print(docked,'of 20 at recorded homes. No saved target state or real-time turtle identity is inferred.')
if __name__=='__main__':
    cli=argparse.ArgumentParser(description=__doc__)
    cli.add_argument('--project',type=Path,default=Path(__file__).resolve().parents[2])
    inspect(cli.parse_args().project.resolve())
