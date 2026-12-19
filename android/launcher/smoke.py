import os,re,time,subprocess,xml.etree.ElementTree as ET
PKG='ae.alsafi.home.preview9'
def adb(*args,check=True):
 r=subprocess.run(['adb',*args],capture_output=True,text=True)
 if check and r.returncode:raise RuntimeError(r.stderr+r.stdout)
 return r.stdout
os.makedirs('screenshots',exist_ok=True)
def nodes():
 adb('shell','uiautomator','dump','/sdcard/alsafi-ui.xml')
 return list(ET.fromstring(adb('shell','cat','/sdcard/alsafi-ui.xml')).iter('node'))
def find(text):
 for n in nodes():
  if n.attrib.get('text')==text:return n
 raise AssertionError('Missing UI: '+text)
def tap(text):
 n=find(text);v=list(map(int,re.findall(r'\d+',n.attrib['bounds'])));adb('shell','input','tap',str((v[0]+v[2])//2),str((v[1]+v[3])//2));time.sleep(.8)
def screenshot(name):
 with open('screenshots/'+name+'.png','wb') as f:subprocess.run(['adb','exec-out','screencap','-p'],stdout=f,check=True)
def home():adb('shell','am','start','-W','-n',PKG+'/ae.alsafi.home.Home');time.sleep(1)
adb('install','-r','AlSafi-Smart-Launcher-0.9-preview.apk')
for permission in ['android.permission.READ_MEDIA_IMAGES','android.permission.READ_MEDIA_VIDEO']:
 adb('shell','pm','grant',PKG,permission)
for name in ['a','b']:
 out=adb('shell','content','insert','--uri','content://media/external_primary/images/media','--bind','_display_name:s:'+name+'.png','--bind','mime_type:s:image/png','--bind','relative_path:s:Pictures/AlSafiFixture','--bind','is_pending:i:1')
 match=re.search(r'content://[^\\s]+',out);assert match,out
 uri=match.group(0)
 with open('res/drawable/logo.png','rb') as f:
  result=subprocess.run(['adb','shell','content','write','--uri',uri],input=f.read(),capture_output=True)
  assert result.returncode==0,result.stderr
 adb('shell','content','update','--uri',uri,'--bind','is_pending:i:0')
time.sleep(2)
print(adb('shell','content','query','--uri','content://media/external/images/media','--projection','_id:_display_name:_size'))

home();find('خطتي ومهامي');screenshot('launcher-home')
tap('خطتي ومهامي');find('الخطة السنوية');screenshot('annual-plan')
tap('الربط وAI');find('فتح ChatGPT');find('تعيين اختصار Muse أو تطبيق مهام آخر');screenshot('connections')
home();adb('shell','am','start','-W','-a','android.intent.action.SEND','-t','text/plain','--es','android.intent.extra.TEXT','AlSafi-SHARE-FIXTURE','-n',PKG+'/ae.alsafi.home.Home');time.sleep(1)
assert any(n.attrib.get('text')=='AlSafi-SHARE-FIXTURE' for n in nodes()),'share text not received'
screenshot('share-preview');adb('shell','input','keyevent','4');time.sleep(.5)
tap('مراجعة المساحة والمكررات');find('فحص صور وفيديوهات الاستوديو المتاحة');screenshot('storage-review');tap('فحص صور وفيديوهات الاستوديو المتاحة');time.sleep(5)
screenshot('duplicate-scan-state')
print('SCAN UI:',[n.attrib.get('text') for n in nodes() if n.attrib.get('text')])
assert any('مجموعات مطابقة: 1' in n.attrib.get('text','') for n in nodes()),'expected exact duplicate group'
for attempt in range(4):
 if any('احتفاظ إجباري بنسخة:' in n.attrib.get('text','') for n in nodes()):break
 adb('shell','input','swipe','500','1900','500','700','300');time.sleep(.3)
assert any('احتفاظ إجباري بنسخة:' in n.attrib.get('text','') for n in nodes()),'retained copy missing'
# Move back to the selection controls above the retained-copy rows.
adb('shell','input','swipe','500','700','500','1800','300');time.sleep(.3)
screenshot('duplicate-review');tap('تحديد النسخ الزائدة • الاحتفاظ بنسخة من كل مجموعة');tap('مراجعة المحدد ونقله إلى سلة الاستوديو');find('نقل 1 نسخة إلى السلة؟');screenshot('trash-app-confirmation');adb('shell','input','keyevent','4');time.sleep(.5)
# Cancel before any system trash action: fixture files must remain intact.
assert 'a.png' in adb('shell','content','query','--uri','content://media/external/images/media','--projection','_display_name') and 'b.png' in adb('shell','content','query','--uri','content://media/external/images/media','--projection','_display_name'),'cancel removed file'
adb('install','-r','fixture.apk');home();tap('التطبيقات')
edit=next(n for n in nodes() if n.attrib.get('class')=='android.widget.EditText')
v=list(map(int,re.findall(r'\d+',edit.attrib['bounds'])));adb('shell','input','tap',str((v[0]+v[2])//2),str((v[1]+v[3])//2));adb('shell','input','text','AlSafiFixture');time.sleep(1)
assert any(n.attrib.get('text')=='AlSafiFixture' and n.attrib.get('class')!='android.widget.EditText' for n in nodes()),'installed app not discovered'
adb('uninstall','ae.alsafi.fixture');time.sleep(1)
assert not any(n.attrib.get('text')=='AlSafiFixture' and n.attrib.get('class')!='android.widget.EditText' for n in nodes()),'removed app still shown'
assert adb('shell','pidof',PKG).strip(),'process missing'
logs=adb('logcat','-d','-s','AndroidRuntime:E');assert ('Process: '+PKG) not in logs,logs
print('PASS: Android emulator launch, branded home, annual plan, truthful connections, share preview, gallery exact-duplicate group, retained copy, cancellation preserves files, install/uninstall sync; no launcher runtime crash.')
