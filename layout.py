"""Generate the signed widget descriptor and original branch icon."""
import json
from pathlib import Path
from PIL import Image, ImageDraw

INK, GRAY, MINT, PURPLE, GOLD = '#f0f6fc','#a2b3c9','#62e6ab','#c4a4ff','#ffcd70'
BG, TILE = '#0d131d','#192433'
DATA='values.live.data.'
def text(label,box,size,ink=INK,bold=False,align='center',**kw):
    return dict(op='text',box=box,text=label,size=size,bold=bold,align=align,color=ink,**kw)

def rect(box,ink=TILE,radius=10):
    return dict(op='rect',box=box,color=ink,radius=radius)

def val(key):
    return '{'+DATA+key+'}'

def messages(size):
    labels={'setup':'Open GitHub Repos','deploy':'Deploy to Core','loading':'Refreshing…',
            'error':'Check Core connection','offline':'Studio offline'}
    box=[25,325,950,350]
    auth=[text(val('notice'),[30,190,940,180],size,GRAY,True,when=DATA+'notice'),
          text(val('detail'),[20,385,960,180],size,INK,True,when=DATA+'notice'),
          text(val('code'),[35,600,930,235],round(size*1.35),MINT,True,when=DATA+'notice')]
    return auth+[text(label,box,size,GRAY,True,when='values.live.status',equals=state)
            for state,label in labels.items()]+[text(val('error'),box,size,GOLD,True,when=DATA+'error')]

def compact(small):
    scale=0.56 if small else 1
    def t(label,box,font,ink=INK,bold=False):
        return text(label,box,round(font*scale),ink,bold)
    nodes=[t(val('total'),[40,153,920,320],76,INK,True),
           t('OPEN',[120,460,760,94],16,GRAY,True)]
    for x,label,key,ink in [(45,'Issues','issues',MINT),(520,'PRs','prs',PURPLE)]:
        nodes.extend([rect([x,600,435,292],TILE,7 if small else 14),
                      t(val(key),[x+20,607,395,164],31,ink,True),
                      t(label,[x+20,762,395,103],18,GRAY,True)])
    nodes.extend([rect([420,941,160,14],'#60748e',2)])
    return dict(elements=[text('{values.title}',[0,0,1000,160],18,INK,True),
                          dict(op='group',box=[0,0,1000,1000],when=DATA+'ready',children=nodes),
                          *messages(13 if small else 24)])

def expanded():
    header=[text('@'+val('login'),[19,35,162,165],26,INK,True,'left'),
            text(val('count')+' repos',[19,212,162,125],19,GRAY,False,'left'),
            text(val('total')+' open',[19,378,164,205],34,INK,True,'left'),
            text(val('issues')+' issues',[19,610,78,138],20,MINT,True,'left'),
            text(val('prs')+' PRs',[100,610,82,138],20,PURPLE,True,'left'),
            text(val('page'),[19,798,162,135],18,GRAY,False,'left'),
            rect([190,60,1,880],'#2d3b4e',0)]
    card=[rect([0,0,1000,1000],TILE,15),
          text('{item.name}',[60,38,880,190],22,INK,True,'left'),
          rect([60,264,880,5],'#304055',0)]
    for x,label,key,ink in [(55,'Issues','issues',MINT),(520,'PRs','prs',PURPLE)]:
        card+=[text('{item.'+key+'}',[x,286,420,244],35,ink,True),
               text(label,[x,535,420,135],18,GRAY)]
    card += [text('Stars {item.stars}',[48,758,440,158],19,GOLD,True),
             text('Forks {item.forks}',[500,758,450,158],18,GRAY)]
    header.append(dict(op='grid',source=DATA+'rows',columns=5,gap=10,box=[204,53,785,894],children=card))
    header.append(text('No matching repositories',[205,250,760,500],26,GRAY,unless=DATA+'count'))
    return [dict(op='group',box=[0,0,1000,1000],children=header,when=DATA+'ready'),*messages(30)]

layout=dict(large=compact(False),small=compact(True),expanded=expanded())
panel=dict(api=2,live=dict(api=1,interval=30,expandedSlots=5,pageSeconds=10),
           settings=dict(api=1,fields=[
               dict(key='connection',type='choice',label='GitHub account',default='connect',
                    options=[dict(value='connect',label='Sign in with GitHub'),
                             dict(value='saved',label='Use saved login only'),
                             dict(value='logout',label='Sign out on this Core')],
                    help='Deploy, then enter the code shown in the widget preview at github.com/login/device. All cards on this Core share one login.'),
               dict(key='repositories',type='string',label='Repository names',maxLength=2048,default='',
                    help='Separate names with commas, e.g. website, docs. Leave blank for all accessible repos. Never enter a token here.'),
               dict(key='sort',type='choice',label='Sort repositories by',default='total',
                    options=[dict(value=k,label=v) for k,v in [('total','Most open items'),('issues','Most issues'),
                             ('prs','Most pull requests'),('stars','Most stars'),('name','Name (A–Z)')]]),
               dict(key='onlyOpen',type='boolean',label='Only repos with open issues or PRs',default=False)]),
           help='To switch accounts, deploy Sign out on this Core first. Then select Sign in with GitHub and deploy again.',
           layout=layout)
widget=dict(name='GitHub Repos',id='repos',kind='scene',background=BG,accent=MINT,textColor=INK,studio=panel)
package=dict(widgetApi=1,runtime='studio-native-v1',widgets=[widget])
Path('widget.json').write_text(json.dumps(package,indent=2,ensure_ascii=False)+'\n',encoding='utf-8',newline='\n')

icon=Image.new('RGB',(1024,1024),BG)
draw=ImageDraw.Draw(icon)
draw.line((342,246,342,780),INK,66)
draw.line([(342,665),(342,599),(359,540),(403,500),(475,482),(587,482),(648,467),(694,420),(708,364),(708,270)],PURPLE,66,joint='curve')
for x,y,c in [(342,244,MINT),(342,780,MINT),(708,244,PURPLE)]:
    draw.ellipse((x-118,y-118,x+118,y+118),fill=c)
    draw.ellipse((x-53,y-53,x+53,y+53),fill=BG)
icon.resize((512,512),Image.Resampling.LANCZOS).save('icon.png')
