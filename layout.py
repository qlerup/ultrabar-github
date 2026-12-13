"""Generate the standalone widget descriptor and original branch icon."""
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
    labels={'setup':'Sign in via Studio','loading':'Refreshing…',
            'error':'Check GitHub access','offline':'Studio offline'}
    return [text(label,[25,325,950,350],size,GRAY,True,when='values.live.status',equals=state)
            for state,label in labels.items()]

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
            text('‹  '+val('page')+'  ›',[19,798,162,135],18,GRAY,False,'left'),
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
source=dict(
    clientId='Iv23lieoBaYRSh5nVJYo',
    deviceUrl='https://github.com/login/device/code',
    verifyUrl='https://github.com/login/device',
    tokenUrl='https://github.com/login/oauth/access_token',
    manageUrl='https://github.com/apps/ultrabar-github-repos/installations/new',
    queryUrl='https://api.github.com/graphql',
    query=('query($after:String){viewer{login repositories(first:50,after:$after,'
           'ownerAffiliations:[OWNER],isArchived:false){pageInfo{hasNextPage endCursor} nodes{'
           'name stargazerCount forkCount issues(states:OPEN){totalCount} pullRequests(states:OPEN){totalCount} '
           'latestIssue:issues(first:1,orderBy:{field:CREATED_AT,direction:DESC}){nodes{number}} '
           'latestPR:pullRequests(first:1,orderBy:{field:CREATED_AT,direction:DESC}){nodes{number}}}}}}'),
    account='viewer.login',collection='viewer.repositories',name='name',
    metrics=dict(issues='issues.totalCount',prs='pullRequests.totalCount',stars='stargazerCount',forks='forkCount',
                 issueNumber='latestIssue.nodes.0.number',prNumber='latestPR.nodes.0.number'),
    sum=['issues','prs'],selection='repositories',sort='sort',active='onlyOpen',pageSize=5,
    labels=dict(account='GitHub account',connect='Sign in with GitHub',switch='Switch account',
                disconnect='Sign out',manage='Manage GitHub access',refresh='Refresh repositories',all='All repositories'))
panel=dict(api=2,live=dict(api=1,interval=120,expandedSlots=5,pageSeconds=10,desktop=source,swipe=True,
               changes=dict(issue=dict(metric='issueNumber',enabled='notifyIssues'),
                            pr=dict(metric='prNumber',enabled='notifyPRs'))),
           notifications=dict(issue=dict(title='GitHub · New issue',message='New issue activity in {source}',kind='info'),
                              pr=dict(title='GitHub · New pull request',message='New pull request activity in {source}',kind='info')),
           settings=dict(api=1,fields=[
               dict(key='repositories',type='string',label='Repositories',maxLength=2048,default='',
                    help='Grant access using Manage GitHub access, then refresh repositories.'),
               dict(key='background',type='color',label='Background color',default=BG),
               dict(key='sort',type='choice',label='Sort repositories by',default='total',
                    options=[dict(value=k,label=v) for k,v in [('total','Most open items'),('issues','Most issues'),
                             ('prs','Most pull requests'),('stars','Most stars'),('name','Name (A–Z)')]]),
               dict(key='onlyOpen',type='boolean',label='Only repos with open issues or PRs',default=False),
               dict(key='notifyIssues',type='boolean',label='Notify on new issues',default=True),
               dict(key='notifyPRs',type='boolean',label='Notify on new pull requests',default=True,
                    help='Silent Core banners for selected repositories. Swipe left or right on the expanded card to browse.')]),
           help='Use Manage GitHub access to install the app or grant private repository access. Shows non-archived repositories you own. All GitHub cards in Studio share this account.',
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
