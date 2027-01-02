# every mod block model whose corners the wind's test (PlantSway) takes for a plant's though it is no cross
import json,glob,os
R='src/main/resources/assets/otherside/models/block/'
def load(p):
    return json.load(open(p,encoding='utf-8'))
def els(name,d=0):
    p=R+name.split('block/')[-1]+'.json'
    if not os.path.exists(p) or d>6: return []
    j=load(p)
    if 'elements' in j: return j['elements']
    par=j.get('parent','')
    return els(par,d+1) if par.startswith('otherside:block/') else []
def fr(v): return v-__import__('math').floor(v)
def hit(x,y,z):
    fx,fy,fz=fr(x/16),fr(y/16),fr(z/16)
    if not(fy<.02 or fy>.98): return False
    if not(.02<fx<.98 and .02<fz<.98): return False
    dx,dz=abs(fx-.5),abs(fz-.5)
    return dx>.3 and abs(dx-dz)<.06
for f in sorted(glob.glob(R+'**/*.json',recursive=True)):
    n=os.path.relpath(f,R)[:-5].replace('\\','/')
    bad=[]
    for i,e in enumerate(els(n)):
        if 'rotation' in e: continue
        a,b=e['from'],e['to']
        for y in {a[1],b[1]}:
            c=[(x,z) for x in(a[0],b[0]) for z in(a[2],b[2]) if hit(x,y,z)]
            if c and any(k in e['faces'] for k in('north','south','east','west','up','down')) : bad.append((i,y,len(c)))
    if bad: print(n,bad[:8],len(bad))
