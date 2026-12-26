using System.Diagnostics;
using System.IO.Compression;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;

namespace Spool;

// The running program cannot overwrite itself. A temporary copy of this exact
// executable waits for the UI to exit and then replaces only files in the package.
static class UpdateInstaller
{
    internal static readonly string Main="Spool.exe";
    static string Unique()=>Guid.NewGuid().ToString("N");
    internal static void CleanCache(){
        try{
            if(!Directory.Exists(WindowsUpdates.Cache))return;
            foreach(var f in new DirectoryInfo(WindowsUpdates.Cache).GetFiles()){
                if(f.LastWriteTimeUtc>DateTime.UtcNow.AddDays(-1))continue;
                if(System.Text.RegularExpressions.Regex.IsMatch(f.Name,@"\A(spool-worker-[a-f0-9]{32}\.exe|[a-f0-9]{32}\.part)\z"))
                    try{f.Delete();}catch(IOException){}
            }
        }catch(IOException){}catch(UnauthorizedAccessException){}
    }
    internal static async Task Start(string expected,bool persian){
        if(!WindowsPackage.Stable(expected)||!Path.GetFileName(Application.ExecutablePath).Equals(Main,StringComparison.OrdinalIgnoreCase))
            throw new InvalidOperationException();
        string worker=Path.Combine(WindowsUpdates.Cache,"spool-worker-"+Unique()+".exe");
        await Task.Run(()=>File.Copy(Application.ExecutablePath,worker));
        var options=new ProcessStartInfo(worker,"--apply-update"){
            UseShellExecute=false,WorkingDirectory=WindowsUpdates.Cache,CreateNoWindow=true,
            RedirectStandardInput=true,RedirectStandardOutput=true
        };
        using var process=Process.Start(options)??throw new IOException();
        await process.StandardInput.WriteLineAsync($"{Environment.ProcessId} {expected} {(persian?1:0)}");
        await process.StandardInput.FlushAsync();
        string? status=await process.StandardOutput.ReadLineAsync().WaitAsync(TimeSpan.FromMinutes(2));
        if(status=="INVALID")throw new InvalidDataException();
        if(status!="READY")throw new IOException(status);
        await process.StandardInput.WriteLineAsync("INSTALL");
        await process.StandardInput.FlushAsync();
    }
    static string SafeName(ZipArchiveEntry entry){
        string raw=entry.FullName.Replace('\\','/');
        if(!raw.StartsWith("Spool/",StringComparison.Ordinal)||raw.Length>240||entry.Length>WindowsPackage.Limit)
            throw new InvalidDataException();
        string name=raw[6..];
        if(!(name.StartsWith("web/",StringComparison.Ordinal)||name is "Spool.exe" or "LICENSE" or "README.md"
            or "Microsoft.Web.WebView2.Core.xml" or "Microsoft.Web.WebView2.WinForms.xml"))throw new InvalidDataException();
        foreach(string part in name.Split('/'))
            if(part.Length==0||part is "." or ".."||part.EndsWith('.')||part.EndsWith(' ')||part.IndexOfAny(Path.GetInvalidFileNameChars())>=0)
                throw new InvalidDataException();
        return name;
    }
    static void CheckPath(string location,string name){
        foreach(var part in name.Split('/')){
            location=Path.Combine(location,part);
            try{
                if((File.GetAttributes(location)&FileAttributes.ReparsePoint)!=0)throw new InvalidDataException();
            }catch(FileNotFoundException){}catch(DirectoryNotFoundException){}
        }
    }
    internal static List<string> Extract(Stream source,string stage,string location){
        using var zip=new ZipArchive(source,ZipArchiveMode.Read,true);
        if(zip.Entries.Count is 0 or >4096)throw new InvalidDataException();
        var paths=new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        long total=0;
        foreach(var entry in zip.Entries){
            var name=SafeName(entry);
            if(!paths.Add(name)||(total+=entry.Length)>256*1024*1024)throw new InvalidDataException();
            CheckPath(location,name);
            var file=Path.Combine(stage,name);
            Directory.CreateDirectory(Path.GetDirectoryName(file)!);
            entry.ExtractToFile(file);
        }
        foreach(var required in new[]{"Spool.exe","web/index.html","web/app.js","web/updates.js","web/content/templates.json"})
            if(!paths.Contains(required))throw new InvalidDataException();
        return paths.OrderBy(p=>p==Main?1:0).ToList();
    }
    static void ValidateExecutable(string file,string expected){
        var info=FileVersionInfo.GetVersionInfo(file);
        if(info.ProductVersion?.Split('+')[0]!=expected||info.CompanyName!="EmotionChipMissing"||info.ProductName!="Spool")
            throw new InvalidDataException();
        // The signed envelope authenticates every byte of the ZIP. Also require
        // the embedded Authenticode certificate to match this installation.
        using var publisher=WindowsPackage.Publisher();
        // X509CertificateLoader supports raw certificates, not a signed PE container.
#pragma warning disable SYSLIB0057
        using var signed=X509Certificate.CreateFromSignedFile(file);
#pragma warning restore SYSLIB0057
        if(!publisher.RawData.AsSpan().SequenceEqual(signed.GetRawCertData()))throw new InvalidDataException();
    }

    internal static void ReplaceFiles(string location,string work,List<string> names,Action launch){
        var replaced=new Stack<(string Target,string? Backup)>();
        try{
            foreach(string name in names){
                CheckPath(location,name);
                string target=Path.Combine(location,name);
                string next=Path.Combine(work,"new",name);
                Directory.CreateDirectory(Path.GetDirectoryName(target)!);
                if(File.Exists(target)){
                    string backup=Path.Combine(work,"old",name);
                    Directory.CreateDirectory(Path.GetDirectoryName(backup)!);
                    File.Replace(next,target,backup);
                    replaced.Push((target,backup));
                }else{
                    File.Move(next,target);
                    replaced.Push((target,null));
                }
            }
            launch();
        }catch{
            bool restored=true;
            while(replaced.TryPop(out var previous)){
                try{
                    if(previous.Backup!=null)File.Move(previous.Backup,previous.Target,true);
                    else File.Delete(previous.Target);
                }catch{restored=false;}
            }
            if(!restored)throw new RecoveryRequired(work);
            throw;
        }
    }
    sealed class RecoveryRequired(string work):IOException(work){}
    static void Restart(string app){
        using var restarted=Process.Start(new ProcessStartInfo(app){UseShellExecute=false,WorkingDirectory=Path.GetDirectoryName(app)!})
            ??throw new IOException();
    }
    internal static int RunWorker(Action<string>? restart=null){
        restart??=Restart;
        if(!Console.IsInputRedirected||!Console.IsOutputRedirected)return 1;
        string? work=null,app=null;
        bool install=false,fa=false;
        try{
            string[] request=(Console.ReadLine()??"").Split(' ');
            if(request.Length!=3||!WindowsPackage.Stable(request[1]))return 1;
            fa=request[2]=="1";
            using var parent=Process.GetProcessById(int.Parse(request[0]));
            app=parent.MainModule!.FileName;
            if(!Path.GetFileName(app).Equals(Main,StringComparison.OrdinalIgnoreCase)||parent.SessionId!=Process.GetCurrentProcess().SessionId)
                throw new InvalidDataException();
            using(var own=File.OpenRead(Environment.ProcessPath!))
            using(var original=File.OpenRead(app))
                if(!SHA256.HashData(own).AsSpan().SequenceEqual(SHA256.HashData(original)))throw new InvalidDataException();
            string location=Path.GetDirectoryName(app)!;
            foreach(var instance in Process.GetProcessesByName("Spool")){
                using(instance){
                    if(instance.Id==parent.Id||instance.SessionId!=parent.SessionId)continue;
                    try{
                        if(string.Equals(instance.MainModule?.FileName,app,StringComparison.OrdinalIgnoreCase))
                            throw new IOException("Close the other copy of Spool.");
                    }catch(System.ComponentModel.Win32Exception){}catch(InvalidOperationException){}
                }
            }
            work=Path.Combine(location,".spool-update-"+Unique());
            Directory.CreateDirectory(work);
            var (pkg,stream)=new WindowsUpdates().ForInstall(request[1]);
            List<string> files;
            using(stream)files=Extract(stream,Path.Combine(work,"new"),location);
            ValidateExecutable(Path.Combine(work,"new",Main),pkg.Version);
            Console.WriteLine("READY");Console.Out.Flush();
            if(Console.ReadLine()!="INSTALL"||!parent.WaitForExit(30000))return 1;
            install=true;
            ReplaceFiles(location,work,files,()=>restart(app));
            try{File.Delete(Path.Combine(WindowsUpdates.Cache,pkg.Sha256+".zip"));}catch(IOException){}catch(UnauthorizedAccessException){}
            return 0;
        }catch(Exception e){
            if(!install){try{Console.WriteLine(e is InvalidDataException?"INVALID":"FAILED");}catch(IOException){}return 1;}
            if(e is RecoveryRequired)work=null; // Preserve backups if another process blocked rollback.
            else try{restart(app!);}catch{}
            MessageBox.Show(fa?"به‌روزرسانی انجام نشد. اسپول را ببندید و نسخهٔ جدید را از گیت‌هاب دریافت کنید.":
                "Spool could not finish updating. Close other copies and try again, or download the ZIP from GitHub.",
                "Spool",MessageBoxButtons.OK,MessageBoxIcon.Warning);
            return 1;
        }finally{
            if(work!=null)try{Directory.Delete(work,true);}catch(IOException){}catch(UnauthorizedAccessException){}
        }
    }
}
