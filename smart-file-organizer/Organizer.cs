using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Windows.Forms;

namespace SafiOrganizer {
    sealed class Plan {
        public string Name, Relative, Category, Target, LocalPath;
        public long Size;
        public DateTime Modified;
        public dynamic Parent, Object;
        public bool Portable;
        public string Backup;
    }
    static class Rules {
        public const string Organized = "Safi_Organized";
        static readonly Dictionary<string,string> Types = new Dictionary<string,string>(StringComparer.OrdinalIgnoreCase);
        static Rules() {
            Add("Photos","jpg jpeg png gif heic heif webp bmp tif tiff dng raw svg");
            Add("Videos","mp4 mov avi mkv m4v webm 3gp mts mpeg mpg");
            Add("Audio","mp3 wav m4a aac flac ogg opus amr wma");
            Add("Documents","pdf doc docx xls xlsx ppt pptx txt rtf csv odt ods odp epub");
            Add("Archives","zip rar 7z tar gz bz2");
            Add("Installers","apk exe msi");
        }
        static void Add(string group,string extensions) {
            foreach(string ext in extensions.Split(' ')) Types["."+ext]=group;
        }
        public static string Category(string name) {
            string g; return Types.TryGetValue(Path.GetExtension(name),out g)?g:"Other";
        }
        public static bool Skip(string name) {
            return name.StartsWith(".") || new[]{"Android","LOST.DIR","System Volume Information","$RECYCLE.BIN","Windows","Program Files","Program Files (x86)","ProgramData",Organized}.Contains(name,StringComparer.OrdinalIgnoreCase);
        }
        public static string SafeName(string name) {
            if(String.IsNullOrWhiteSpace(name) || name=="." || name==".." || name.IndexOfAny(Path.GetInvalidFileNameChars())>=0 || name.TrimEnd(' ','.')!=name) throw new IOException("Invalid name");
            return name;
        }
        public static string Target(Plan p) {
            return Organized+"\\"+p.Category+"\\"+(p.Modified.Year>=1980 && p.Modified.Year<=2100?p.Modified.ToString("yyyy-MM"):"Unknown-date")+"\\"+SafeName(p.Name);
        }
        public static string Hash(string path) {
            using(var stream=File.Open(path,FileMode.Open,FileAccess.Read,FileShare.Read))
            using(var sha=SHA256.Create()) return BitConverter.ToString(sha.ComputeHash(stream)).Replace("-","");
        }
        public static string LocalDir(string path) {
            string full=Path.GetFullPath(path);
            if(full.StartsWith(@"\\") || new DriveInfo(Path.GetPathRoot(full)).DriveType==DriveType.Network) throw new IOException("Network path not allowed");
            foreach(string key in new[]{"OneDrive","OneDriveConsumer","OneDriveCommercial"}) {
                string sync=Environment.GetEnvironmentVariable(key);
                if(!String.IsNullOrWhiteSpace(sync) && (full.TrimEnd('\\')+"\\").StartsWith(Path.GetFullPath(sync).TrimEnd('\\')+"\\",StringComparison.OrdinalIgnoreCase)) throw new IOException("Synced folder not allowed");
            }
            DirectoryInfo d=new DirectoryInfo(full);
            for(;d!=null;d=d.Parent) if(d.Exists && (d.Attributes&FileAttributes.ReparsePoint)!=0) throw new IOException("Reparse-point path not allowed");
            return full;
        }
        public static void VerifiedMove(string source,string target,string hash){if(File.Exists(target)||Directory.Exists(target))throw new IOException("Destination occupied");if(Hash(source)!=hash)throw new IOException("Source hash changed");File.Move(source,target);if(!File.Exists(target)||File.Exists(source))throw new IOException("Move not confirmed");}
        public static string UniqueLocal(string folder,string name) {
            string stem=Path.GetFileNameWithoutExtension(name),ext=Path.GetExtension(name);
            for(int i=0;i<10000;i++) {
                string f=Path.Combine(folder,i==0?name:stem+" ("+i+")"+ext);
                if(!File.Exists(f)&&!Directory.Exists(f)) return f;
            }
            throw new IOException("Too many name conflicts");
        }
    }

    sealed class OrganizerForm : Form {
        readonly Button phone=new Button(), pc=new Button(), scan=new Button(), move=new Button(), undo=new Button(), cancel=new Button(), logs=new Button();
        readonly ComboBox language=new ComboBox();
        readonly Label source=new Label(), status=new Label(), title=new Label(), privacy=new Label();
        readonly DataGridView grid=new DataGridView();
        readonly ProgressBar progress=new ProgressBar();
        readonly List<Plan> plans=new List<Plan>();
        readonly List<Plan> completed=new List<Plan>();
        string root,session;
        dynamic shell, deviceRoot;
        bool busy,stop,arabic,portable;
        int errors;
        readonly string data=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Mousa Safi Smart File Organizer");
        public OrganizerForm() {
            Text="Mousa Safi Smart File Organizer";
            Size=new Size(1120,720); MinimumSize=new Size(860,580);
            StartPosition=FormStartPosition.CenterScreen; Font=new Font("Segoe UI",10); BackColor=Color.FromArgb(241,245,249);
            var main=new TableLayoutPanel { Dock=DockStyle.Fill,Padding=new Padding(18),RowCount=6,ColumnCount=1 };
            main.RowStyles.Add(new RowStyle(SizeType.Absolute,44));
            main.RowStyles.Add(new RowStyle(SizeType.Absolute,40));
            main.RowStyles.Add(new RowStyle(SizeType.Absolute,48));
            main.RowStyles.Add(new RowStyle(SizeType.Percent,100));
            main.RowStyles.Add(new RowStyle(SizeType.Absolute,30));
            main.RowStyles.Add(new RowStyle(SizeType.Absolute,45));
            Controls.Add(main);
            var head=new FlowLayoutPanel{Dock=DockStyle.Fill,WrapContents=false};
            title.Text="Mousa Safi Smart File Organizer"; title.Font=new Font("Segoe UI",19,FontStyle.Bold); title.AutoSize=true; title.ForeColor=Color.FromArgb(10,46,64);
            language.DropDownStyle=ComboBoxStyle.DropDownList; language.Items.AddRange(new object[]{"العربية","English"}); language.Width=100;
            head.Controls.Add(title); head.Controls.Add(language); main.Controls.Add(head,0,0);
            privacy.TextAlign=ContentAlignment.MiddleLeft; privacy.Dock=DockStyle.Fill; privacy.ForeColor=Color.FromArgb(15,118,110); main.Controls.Add(privacy,0,1);
            var tools=new FlowLayoutPanel{Dock=DockStyle.Fill,WrapContents=false}; main.Controls.Add(tools,0,2);
            foreach(var b in new[]{phone,pc,scan,move,undo,cancel,logs}) {
                b.AutoSize=true; b.Height=38; b.Padding=new Padding(7,3,7,3); b.FlatStyle=FlatStyle.Flat; b.FlatAppearance.BorderSize=0; b.BackColor=Color.FromArgb(221,231,240); tools.Controls.Add(b);
            }
            move.BackColor=Color.FromArgb(14,116,144); move.ForeColor=Color.White;
            grid.Dock=DockStyle.Fill; grid.AllowUserToAddRows=false; grid.AllowUserToDeleteRows=false; grid.RowHeadersVisible=false; grid.BackgroundColor=Color.White; grid.AutoSizeColumnsMode=DataGridViewAutoSizeColumnsMode.Fill;
            grid.Columns.Add(new DataGridViewCheckBoxColumn{Name="selected",HeaderText="✓",FillWeight=12});
            foreach(string n in new[]{"file","type","size","target","note"}) grid.Columns.Add(new DataGridViewTextBoxColumn{Name=n,ReadOnly=true});
            grid.Columns["file"].FillWeight=130; grid.Columns["type"].FillWeight=50; grid.Columns["size"].FillWeight=40; grid.Columns["target"].FillWeight=155; grid.Columns["note"].FillWeight=60;
            main.Controls.Add(grid,0,3);
            progress.Dock=DockStyle.Fill; main.Controls.Add(progress,0,4);
            var footer=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=2}; footer.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,60));footer.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,40));
            source.Dock=DockStyle.Fill;status.Dock=DockStyle.Fill;source.AutoEllipsis=true;status.AutoEllipsis=true;footer.Controls.Add(source,0,0);footer.Controls.Add(status,1,0);main.Controls.Add(footer,0,5);
            phone.Click+=(s,e)=>SelectPhone(); pc.Click+=(s,e)=>SelectPC(); scan.Click+=(s,e)=>Scan();
            move.Click+=(s,e)=>Execute();undo.Click+=(s,e)=>Undo();cancel.Click+=(s,e)=>stop=true;logs.Click+=(s,e)=>{Directory.CreateDirectory(data);System.Diagnostics.Process.Start("explorer.exe","\""+data+"\"");};
            language.SelectedIndexChanged+=(s,e)=>{arabic=language.SelectedIndex==0;Translate();}; language.SelectedIndex=0;
            FormClosing+=(s,e)=>{if(busy){stop=true;e.Cancel=true;}};
            Directory.CreateDirectory(data); RefreshButtons();
        }
        string T(string en,string ar){return arabic?ar:en;}
        void Translate(){
            phone.Text=T("Select USB phone","اختر الهاتف");pc.Text=T("PC folder","مجلد الكمبيوتر");scan.Text=T("Preview","معاينة");move.Text=T("Organize selected","تنظيم المحدد");undo.Text=T("Undo session","تراجع");cancel.Text=T("Stop safely","إيقاف آمن");logs.Text=T("Local backup/log","النسخ والسجل");
            privacy.Text=T("OFFLINE • No network calls • USB moves require local backup • No automatic deletion","محلي بالكامل  •  لا رفع للإنترنت  •  نسخة احتياطية قبل نقل الهاتف  •  لا حذف تلقائي");
            grid.Columns["file"].HeaderText=T("Current file","الملف الحالي");grid.Columns["type"].HeaderText=T("Category","الفئة");grid.Columns["size"].HeaderText=T("MB","م.ب");grid.Columns["target"].HeaderText=T("Proposed destination","المكان المقترح");grid.Columns["note"].HeaderText=T("Status","الحالة");
            if(root==null && deviceRoot==null)source.Text=T("Select a source to begin","اختر مصدر الملفات للبدء");
            RefreshButtons();
        }
        void RefreshButtons(){phone.Enabled=pc.Enabled=language.Enabled=!busy;scan.Enabled=!busy&&(root!=null||deviceRoot!=null);move.Enabled=!busy&&plans.Count>0;undo.Enabled=!busy&&completed.Count>0;cancel.Enabled=busy;logs.Enabled=!busy;grid.Enabled=!busy;}
        void Msg(string m){MessageBox.Show(this,m,Text,MessageBoxButtons.OK,MessageBoxIcon.Information);}
        void Begin(){busy=true;stop=false;errors=0;progress.Style=ProgressBarStyle.Marquee;RefreshButtons();}
        void End(){busy=false;progress.Style=ProgressBarStyle.Blocks;RefreshButtons();}
        void Tick(string s){status.Text=s;Application.DoEvents();}
        void SelectPC(){try{using(var d=new FolderBrowserDialog{Description=T("Choose local personal folder","اختر مجلد ملفاتك المحلي"),ShowNewFolderButton=false})if(d.ShowDialog()==DialogResult.OK){string selected=Rules.LocalDir(d.SelectedPath);if(selected.TrimEnd('\\')==Path.GetPathRoot(selected).TrimEnd('\\')||Rules.Skip(new DirectoryInfo(selected).Name))throw new IOException(T("Select a personal folder, not a system folder or drive root.","اختر مجلداً شخصياً وليس مجلد نظام أو جذر قرص."));root=selected;deviceRoot=null;portable=false;Reset(root);}}catch(Exception ex){Msg(ex.Message);}}
        void SelectPhone(){try{
            if(shell==null)shell=Activator.CreateInstance(Type.GetTypeFromProgID("Shell.Application"));
            dynamic computer=shell.NameSpace(17);
            var folders=new List<object>();var labels=new List<string>();
            dynamic devices=computer.Items();
            for(int i=0;i<Convert.ToInt32(devices.Count);i++){
                try{
                    dynamic d=devices.Item(i);if(!(bool)d.IsFolder||(bool)d.IsFileSystem)continue;
                    dynamic storageItems=d.GetFolder.Items();
                    for(int j=0;j<Convert.ToInt32(storageItems.Count);j++){
                        dynamic st=storageItems.Item(j);if(!(bool)st.IsFolder)continue;
                        folders.Add((object)st.GetFolder);labels.Add(Convert.ToString(d.Name)+" > "+Convert.ToString(st.Name));
                    }
                }catch{}
            }
            if(folders.Count==0){Msg(T("No USB storage found. Unlock your phone, choose USB File transfer, and retry.","لم أجد تخزين الهاتف. افتح القفل واختر نقل الملفات USB ثم أعد المحاولة."));return;}
            int chosen=0;
            if(folders.Count>1){
                using(var dialog=new Form{Text=T("Choose phone storage","اختر تخزين الهاتف"),StartPosition=FormStartPosition.CenterParent,Width=540,Height=350,MinimizeBox=false,MaximizeBox=false}){
                    var list=new ListBox{Dock=DockStyle.Fill};list.Items.AddRange(labels.ToArray());list.SelectedIndex=0;
                    var ok=new Button{Text=T("Select","اختيار"),Dock=DockStyle.Bottom,Height=40,DialogResult=DialogResult.OK};dialog.Controls.Add(list);dialog.Controls.Add(ok);dialog.AcceptButton=ok;
                    if(dialog.ShowDialog(this)!=DialogResult.OK)return;chosen=list.SelectedIndex;
                }
            }
            deviceRoot=folders[chosen];root=null;portable=true;Reset(labels[chosen]);
        }catch(Exception ex){Msg(T("Unlock phone, enable USB File transfer, and retry. ","افتح قفل الهاتف واختر نقل الملفات USB ثم أعد المحاولة. ")+ex.Message);}}
        void Reset(string name){completed.Clear();plans.Clear();grid.Rows.Clear(); source.Text=name;status.Text="";RefreshButtons();}
        void Scan(){Begin();try{plans.Clear();grid.Rows.Clear();if(portable)ScanDevice(deviceRoot,"",0);else ScanPC(root,"",0);
            var sameSize=new HashSet<Plan>(plans.GroupBy(p=>p.Size).Where(g=>g.Count()>1).SelectMany(g=>g));var confirmed=new HashSet<Plan>();
            if(!portable&&!stop)foreach(var group in plans.GroupBy(p=>p.Size).Where(g=>g.Count()>1)){
                var hashes=new Dictionary<string,List<Plan>>();
                foreach(var p in group){if(stop)break;try{Tick(T("Checking same-size files: ","فحص الملفات المتشابهة: ")+p.Name);string h=Rules.Hash(p.LocalPath);if(!hashes.ContainsKey(h))hashes[h]=new List<Plan>();hashes[h].Add(p);}catch{errors++;}}
                foreach(var duplicates in hashes.Values.Where(g=>g.Count>1))foreach(var p in duplicates)confirmed.Add(p);
                if(stop)break;
            }
            foreach(var p in plans){p.Target=Rules.Target(p);string note=p.Size>=100L*1024*1024?T("Large file","ملف كبير"):"";if(confirmed.Contains(p))note+=(note.Length>0?" · ":"")+T("SHA256 match","تطابق SHA256");else if(sameSize.Contains(p))note+=(note.Length>0?" · ":"")+T("Same-size candidate","حجم مطابق (احتمال تكرار)");int row=grid.Rows.Add(true,p.Relative,p.Category,Math.Round(p.Size/1048576.0,2),p.Target,note);grid.Rows[row].Tag=p;}
            status.Text=plans.Count+" "+T("files found; skipped/error: ","ملف؛ متجاوز/خطأ: ")+errors;
        }catch(Exception ex){Msg(ex.Message);}finally{End();}}
        void ScanPC(string dir,string rel,int depth){
            if(stop||depth>64)return;try{
                foreach(string f in Directory.GetFiles(dir)){if(stop)return;try{
                    FileInfo i=new FileInfo(f);
                    if(Rules.Skip(i.Name)||(i.Attributes&(FileAttributes.Hidden|FileAttributes.System|FileAttributes.ReparsePoint))!=0)continue;
                    Rules.SafeName(i.Name);plans.Add(new Plan{Name=i.Name,Relative=Path.Combine(rel,i.Name),LocalPath=f,Category=Rules.Category(i.Name),Size=i.Length,Modified=i.LastWriteTime});
                    if(plans.Count%100==0)Tick(plans.Count+"...");
                }catch{errors++;}}
                foreach(string sub in Directory.GetDirectories(dir)){if(stop)return;try{DirectoryInfo d=new DirectoryInfo(sub);if(Rules.Skip(d.Name)||(d.Attributes&(FileAttributes.Hidden|FileAttributes.System|FileAttributes.ReparsePoint))!=0)continue;ScanPC(sub,Path.Combine(rel,d.Name),depth+1);}catch{errors++;}}
            }catch{errors++;}
        }
        string DeviceName(dynamic x){try{string n=Convert.ToString(x.ExtendedProperty("System.FileName"));if(!String.IsNullOrWhiteSpace(n))return n;}catch{}return Convert.ToString(x.Name);}
        long DeviceSize(dynamic x){try{object v=x.ExtendedProperty("System.Size");if(v!=null){long n=Convert.ToInt64(v);if(n>=0)return n;}}catch{}try{long n=Convert.ToInt64(x.Size);return n>=0?n:-1;}catch{return -1;}}
        DateTime DeviceDate(dynamic x){try{return Convert.ToDateTime(x.ModifyDate);}catch{return DateTime.MinValue;}}
        void ScanDevice(dynamic dir,string rel,int depth){
            if(stop||depth>64)return;
            try{dynamic items=dir.Items();int count=Convert.ToInt32(items.Count);
                for(int i=0;i<count;i++){if(stop)return;try{
                    dynamic x=items.Item(i);string n=Rules.SafeName(DeviceName(x));if(Rules.Skip(n))continue;
                    if((bool)x.IsFolder){ScanDevice(x.GetFolder,Path.Combine(rel,n),depth+1);continue;}
                    long size=DeviceSize(x); if(size<0){errors++;continue;}
                    plans.Add(new Plan{Name=n,Relative=Path.Combine(rel,n),Category=Rules.Category(n),Size=size,Modified=DeviceDate(x),Parent=dir,Object=x,Portable=true});
                    if(plans.Count%50==0)Tick(plans.Count+"...");
                }catch{errors++;}}
            }catch{errors++;}
        }
        dynamic Find(dynamic dir,string name){dynamic list=dir.Items();for(int i=0;i<Convert.ToInt32(list.Count);i++){dynamic a=list.Item(i);if(String.Equals(DeviceName(a),name,StringComparison.OrdinalIgnoreCase))return a;}return null;}
        dynamic DeviceFolder(dynamic dir,string name){
            dynamic x=Find(dir,name);if(x!=null){if(!(bool)x.IsFolder)throw new IOException("Folder name collision: "+name);return x.GetFolder;}
            dir.NewFolder(name,0);
            for(int i=0;i<50;i++){Thread.Sleep(200);Application.DoEvents();x=Find(dir,name);if(x!=null&&(bool)x.IsFolder)return x.GetFolder;}
            throw new IOException("Device did not create folder: "+name);
        }
        dynamic EnsureDevicePath(string path){dynamic d=deviceRoot;foreach(string n in path.Split('\\'))d=DeviceFolder(d,n);return d;}
        static string Line(string v){return Convert.ToBase64String(Encoding.UTF8.GetBytes(v??""));}
        void Journal(string action,Plan p,string src,string dst){Directory.CreateDirectory(data);string file=Path.Combine(data,"journal-"+session+".tsv");
            
            string line=DateTime.Now.ToString("o")+"\t"+action+"\t"+Line(src)+"\t"+Line(dst)+"\t"+Line(p.Backup)+"\t"+p.Size+Environment.NewLine;
            using(var f=new FileStream(file,FileMode.Append,FileAccess.Write,FileShare.Read)){byte[] b=Encoding.UTF8.GetBytes(line);f.Write(b,0,b.Length);f.Flush(true);}
        }
        string Backup(Plan p,int idx){
            string folder=Rules.LocalDir(Path.Combine(data,"Backups",session,idx.ToString("D6")));Directory.CreateDirectory(folder);
            if(new DriveInfo(Path.GetPathRoot(folder)).AvailableFreeSpace<p.Size+16L*1024*1024)throw new IOException("Insufficient local backup space");
            dynamic dest=shell.NameSpace(folder);if(dest==null)throw new IOException("Cannot open backup folder");
            dest.CopyHere(p.Object,0);
            DateTime deadline=DateTime.UtcNow.AddSeconds(Math.Min(3600,Math.Max(180,p.Size/500000)));
            string prior=null;int stable=0;
            while(DateTime.UtcNow<deadline){
                Application.DoEvents();Thread.Sleep(350);
                string[] files=Directory.GetFiles(folder);if(files.Length!=1)continue;
                try{using(var fs=File.Open(files[0],FileMode.Open,FileAccess.Read,FileShare.None)){if(fs.Length!=p.Size){stable=0;continue;}}
                    if(files[0]==prior)stable++;else{prior=files[0];stable=0;}
                    if(stable>=3){string hash=Rules.Hash(files[0]);File.WriteAllText(folder+".sha256",hash+"  "+Path.GetFileName(files[0]));return files[0];}
                }catch(IOException){stable=0;}
            }throw new IOException("Backup not verified. Original not moved.");
        }
        DataGridViewRow RowFor(Plan p){return grid.Rows.Cast<DataGridViewRow>().First(r=>Object.ReferenceEquals(r.Tag,p));}
        void Execute(){
            grid.EndEdit();var chosen=grid.Rows.Cast<DataGridViewRow>().Where(r=>Convert.ToBoolean(r.Cells[0].Value)&&!r.Cells[0].ReadOnly).Select(r=>(Plan)r.Tag).ToList();
            if(chosen.Count==0)return;
            if(MessageBox.Show(this,T("Move selected files into Safi_Organized? Phone files are backed up to this PC before each move. Android/system folders are excluded. Do not disconnect USB.","نقل الملفات المحددة إلى Safi_Organized؟ تحفظ نسخة على الكمبيوتر قبل كل نقل من الهاتف. لا تشمل العملية مجلدات النظام. لا تفصل USB."),Text,MessageBoxButtons.YesNo,MessageBoxIcon.Warning)!=DialogResult.Yes)return;
            Begin();session=DateTime.Now.ToString("yyyyMMdd-HHmmss")+"-"+Guid.NewGuid().ToString("N").Substring(0,6);int done=0;
            try{foreach(var p in chosen){
                if(stop)break;Tick((done+1)+"/"+chosen.Count+"  "+p.Name);
                try{
                    if(p.Portable){
                        dynamic original=Find(p.Parent,p.Name);if(original==null||DeviceSize(original)!=p.Size)throw new IOException("Source changed");
                        p.Object=original;
                        string dir=Path.GetDirectoryName(p.Target);dynamic to=EnsureDevicePath(dir);
                        if(Find(to,p.Name)!=null)throw new IOException("Name collision; left unchanged");
                        p.Backup=Backup(p,plans.IndexOf(p)+1);
                        if(stop)break;
                        if(Find(to,p.Name)!=null)throw new IOException("Name collision; left unchanged");
                        Journal("INTENT",p,p.Relative,p.Target);to.MoveHere(original,0);
                        DateTime end=DateTime.UtcNow.AddSeconds(Math.Min(3600,Math.Max(180,p.Size/500000)));
                        bool ok=false;
                        while(DateTime.UtcNow<end){Thread.Sleep(400);Application.DoEvents();dynamic x=Find(to,p.Name);if(x!=null&&DeviceSize(x)==p.Size&&Find(p.Parent,p.Name)==null){ok=true;break;}}
                        if(!ok)throw new IOException("Phone did not confirm move. Backup retained. Stopping.");
                    }else{
                        var f=new FileInfo(p.LocalPath);if(!f.Exists||f.Length!=p.Size||f.LastWriteTime!=p.Modified)throw new IOException("Source changed");
                        Rules.LocalDir(Path.GetDirectoryName(p.LocalPath));
                        string dst=Path.Combine(root,p.Target);string folder=Rules.LocalDir(Path.GetDirectoryName(dst));Directory.CreateDirectory(folder);dst=Rules.UniqueLocal(folder,p.Name);
                        p.Target=dst;
                        p.Backup=Rules.Hash(p.LocalPath);Journal("INTENT",p,p.LocalPath,dst);
                        Rules.VerifiedMove(p.LocalPath,dst,p.Backup);
                    }
                    completed.Add(p);Journal("DONE",p,p.Portable?p.Relative:p.LocalPath,p.Target);RowFor(p).Cells["note"].Value=T("Moved","تم النقل");RowFor(p).Cells[0].Value=false;RowFor(p).Cells[0].ReadOnly=true;done++;
                }catch(Exception ex){errors++;RowFor(p).Cells["note"].Value=ex.Message;try{Journal("ERROR",p,p.Portable?p.Relative:p.LocalPath,p.Target);}catch{}stop=true;Msg(ex.Message);}
            }}finally{status.Text=done+" "+T("moved; errors: ","تم النقل؛ أخطاء: ")+errors;End();}
        }
        void Undo(){
            if(MessageBox.Show(this,T("Undo the completed moves from this running session?","التراجع عن عمليات النقل المكتملة في الجلسة الحالية؟"),Text,MessageBoxButtons.YesNo)!=DialogResult.Yes)return;
            Begin();int count=0;
            try{for(int i=completed.Count-1;i>=0;i--){if(stop)break;Plan p=completed[i];try{
                if(p.Portable){if(Find(p.Parent,p.Name)!=null)throw new IOException("Source name occupied");
                    dynamic folder=EnsureDevicePath(Path.GetDirectoryName(p.Target));dynamic item=Find(folder,p.Name);
                    if(item==null||DeviceSize(item)!=p.Size)throw new IOException("Destination changed");
                    p.Parent.MoveHere(item,0);bool ok=false;
                    for(int j=0;j<300;j++){Thread.Sleep(400);Application.DoEvents();dynamic original=Find(p.Parent,p.Name);if(original!=null&&DeviceSize(original)==p.Size&&Find(folder,p.Name)==null){ok=true;break;}}
                    if(!ok)throw new IOException("Undo not confirmed; backup retained");
                }else{
                    if(File.Exists(p.LocalPath)||!File.Exists(p.Target)||Rules.Hash(p.Target)!=p.Backup)throw new IOException("File changed or original name occupied");
                    Rules.LocalDir(Path.GetDirectoryName(p.LocalPath));Directory.CreateDirectory(Path.GetDirectoryName(p.LocalPath));Rules.VerifiedMove(p.Target,p.LocalPath,p.Backup);
                }
                Journal("UNDO",p,p.Target,p.Portable?p.Relative:p.LocalPath);completed.RemoveAt(i);count++;
            }catch(Exception ex){Msg(ex.Message);break;}}
            }finally{status.Text=count+" "+T("undone","تم التراجع عنها");End();}
        }
    }
    static class Program {
        [STAThread] static int Main(string[] args){
            if(args.Length==2&&args[0]=="--self-test"){
                try {
                    if(Rules.Category("A.JPG")!="Photos"||Rules.Category("b.unknown")!="Other"||!Rules.Skip("Android")||Rules.Skip("DCIM"))return 1;
                    string root=Path.Combine(Path.GetTempPath(),"SafiTest-"+Guid.NewGuid().ToString("N"));Directory.CreateDirectory(root);
                    try {
                        var p=new Plan{Name="صورة.jpg",Category="Photos",Modified=new DateTime(2026,12,16)};
                        if(!Rules.Target(p).EndsWith("Photos\\2026-12\\صورة.jpg"))return 2;
                        string a=Path.Combine(root,"a.txt");File.WriteAllText(a,"test");string hash=Rules.Hash(a);
                        string b=Rules.UniqueLocal(root,"a.txt");if(a==b)return 3;
                        Rules.VerifiedMove(a,b,hash);if(File.Exists(a)||Rules.Hash(b)!=hash)return 4;
                        Rules.VerifiedMove(b,a,hash);if(Rules.Hash(a)!=hash)return 5;
                        try{Rules.SafeName("..");return 6;}catch(IOException){}
                        File.WriteAllText(b,"do not overwrite");try{Rules.VerifiedMove(a,b,hash);return 7;}catch(IOException){}if(File.ReadAllText(b)!="do not overwrite"||Rules.Hash(a)!=hash)return 8;
                    }finally{Directory.Delete(root,true);}
                    Application.EnableVisualStyles();Application.SetCompatibleTextRenderingDefault(false);using(var form=new OrganizerForm()){form.CreateControl();if(form.Controls.Count!=1)return 9;}
                    File.WriteAllText(args[1],"PASS: classification, exclusions, path generation, collisions, verified move/restore, no overwrite, invalid name, UI constructor");
                    return 0;
                }catch(Exception ex){File.WriteAllText(args[1],ex.ToString());return 99;}
            }
            Application.EnableVisualStyles();Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new OrganizerForm());return 0;
        }
    }
}