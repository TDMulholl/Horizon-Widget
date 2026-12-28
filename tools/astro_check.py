# Compares Sky.java with the ephem library over a year. Usage: astro_check.py sky.csv
import sys, ephem, math
from datetime import datetime, timezone
worst={}
for line in open(sys.argv[1]):
    kind,t,a,b=line.strip().split(',')[:4]
    o=ephem.Observer(); o.lat,o.lon='51.51','-0.13'; o.pressure=1010; o.temp=10
    if kind in('S','M'):
        o.date=datetime.fromtimestamp(int(t)/1000,timezone.utc).replace(tzinfo=None)
        x=ephem.Sun(o) if kind=='S' else ephem.Moon(o)
        alt,az=math.degrees(x.alt),math.degrees(x.az)
        if alt<0.5: continue
        d=[abs(alt-float(a)),abs((az-float(b)+180)%360-180)*math.cos(math.radians(alt))]
        if kind=='M': worst['lit']=max(worst.get('lit',0),abs(x.phase/100-float(line.split(',')[4])))
        worst[kind+' alt']=max(worst.get(kind+' alt',0),d[0]); worst[kind+' az']=max(worst.get(kind+' az',0),d[1])
    else:
        o.pressure=0; o.horizon='-0:34'
        body=ephem.Sun() if kind=='PS' else ephem.Moon()
        for v,f in((int(a),o.next_rising),(int(b),o.next_setting)):
            o.date=datetime.fromtimestamp(v/1000-1200,timezone.utc).replace(tzinfo=None)
            e=f(body).datetime().replace(tzinfo=timezone.utc).timestamp()
            worst[kind+' minutes']=max(worst.get(kind+' minutes',0),abs(e-v/1000)/60)
print({k:round(v,3) for k,v in worst.items()})
