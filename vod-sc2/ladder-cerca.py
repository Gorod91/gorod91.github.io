"""Aggiornamento di ladder.json (sezione Ladder). Uso: python3 vod-sc2/ladder-cerca.py
Non modifica nulla: elenca gli stream degli ultimi 21 giorni da valutare (piu' lunghi di un'ora) e quelli gia' in elenco che non si vedono piu'.
I titoli servono solo per scegliere: possono contenere risultati, non vanno mai copiati nel sito, nei commit o nei messaggi."""
import datetime,json,os,re,urllib.error,urllib.parse,urllib.request
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
YT={'HeroMarine':'UC7rv1GiWm9RCFK503h2nVaQ','SHIN':'UCcsC1X0SyiWcxBTbnjoZ9Ag','Classic':'UCYGKATC0PB6H8yASeYp8-jw',
 'BASILISK (solo Serral; la data vera sta nella descrizione)':'UCJdRmABOFnc5hcy5PgA0JSg',
 'SC2 VodsMan (Clem, MaxPax, Reynor, ByuN, Solar; la data vera sta nel titolo)':'UCwMlBXlJFDUjteYyDl-aGSw'}
TW={'Nicoract':'nicoract','Elazer':'elazer'}
def get(u,data=None,h={}):
    try:
        with urllib.request.urlopen(urllib.request.Request(u,data,{'User-Agent':'Mozilla/5.0','Accept-Language':'en',**h}),timeout=30) as r: return r.status,r.read().decode('utf-8','replace')
    except urllib.error.HTTPError as e: return e.code,''
    except OSError as e: return 0,str(e)
def gql(q):
    s,b=get('https://gql.twitch.tv/gql',json.dumps({'query':q}).encode(),{'Client-ID':'kimne78kx3ncx6brgo4mv6wki5h1ko','Content-Type':'application/json'})
    return (json.loads(b).get('data') or {}) if s==200 else None
def twitch(i):
    """True se lo vede chiunque, False se e' sparito o riservato agli abbonati, None se non si riesce a controllare."""
    d=gql('{video(id:"%s"){id} videoPlaybackAccessToken(id:"%s",params:{platform:"web",playerBackend:"mediaplayer",playerType:"embed"}){value signature}}'%(i,i))
    if d is None: return None
    t=d.get('videoPlaybackAccessToken')
    if not d.get('video') or not t: return False
    s,b=get(f'https://usher.ttvnw.net/vod/{i}.m3u8?'+urllib.parse.urlencode({'nauth':t['value'],'nauthsig':t['signature'],'allow_source':'true','player':'twitchweb'}))
    return True if s==200 and '#EXTM3U' in b else False if s in(403,404,410) else None
def youtube(i):
    s,_=get('https://www.youtube.com/oembed?format=json&url='+urllib.parse.quote('https://www.youtube.com/watch?v='+i,safe=''))
    return True if s==200 else False if s in(400,401,403,404) else None
def visibile(k): return (youtube if k[0]=='y' else twitch)(k[3:])
def durate(c):
    o={}
    for p in('streams','videos'):
        _,b=get(f'https://www.youtube.com/channel/{c}/{p}',h={'Cookie':'SOCS=CAI'})
        for x in b.split('"lockupViewModel":{')[1:]:
            i=re.search(r'/vi/([\w-]{11})/',x);t=re.search(r'"text":"((?:\d+:)?\d+:\d\d)"',x)
            if i and t: o[i[1]]=sum(int(n)*60**k for k,n in enumerate(reversed(t[1].split(':'))))
    return o
def main():
    da=(datetime.date.today()-datetime.timedelta(21)).isoformat()
    L=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'ladder.json')));noti=[v[0] for g in L for v in g['v']];ex=ThreadPoolExecutor(6)
    print('## Gia\' in elenco, da togliere o ricontrollare')
    for k,v in zip(noti,ex.map(visibile,noti)):
        if v is not True: print(k,'NON SI VEDE PIU\': togliere' if v is False else 'non controllato: lasciare')
    for n,c in YT.items():
        s,b=get('https://www.youtube.com/feeds/videos.xml?channel_id='+c);print('\n## YouTube',n,'' if s==200 else f'ERRORE {s}')
        if s!=200: continue
        d=durate(c);A,Y,M=('{http://www.w3.org/2005/Atom}','{http://www.youtube.com/xml/schemas/2015}','{http://search.yahoo.com/mrss/}')
        for e in ET.fromstring(b).iter(A+'entry'):
            i=e.find(Y+'videoId').text
            if 'yt:'+i in noti or d.get(i,0 if d else 9999)<3600 or e.find(A+'published').text[:10]<da: continue
            t=(e.find(f'{M}group/{M}description').text or '').replace('\n',' ')[:200]
            print(json.dumps(['yt:'+i,e.find(A+'published').text[:10],d.get(i),'']),'| visibile:',youtube(i),'|',e.find(A+'title').text,'|',t)
    for n,l in TW.items():
        d=gql('{user(login:"%s"){videos(first:30,sort:TIME,type:ARCHIVE){edges{node{id title publishedAt lengthSeconds game{name}}}}}}'%l);print('\n## Twitch',n,'' if d and d.get('user') else 'ERRORE')
        for e in ((d or {}).get('user') or {'videos':{'edges':[]}})['videos']['edges']:
            v=e['node']
            if 'tw:'+v['id'] in noti or (v['game'] or {}).get('name')!='StarCraft II' or v['lengthSeconds']<3600 or v['publishedAt'][:10]<da: continue
            print(json.dumps(['tw:'+v['id'],v['publishedAt'][:10],v['lengthSeconds'],'']),'| visibile:',twitch(v['id']),'|',v['title'])
main()
