using System.Diagnostics;
using System.IO.Compression;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using System.Text;
using System.Text.Json;

namespace Spool;

// Windows 1.x only. Export the existing WebView2 origin without changing it.
// The converter has no access to the live store through its Moi files root.
sealed class WindowsBridge : IDisposable
{
    const string ZipDigest="5a8b5de610a8e5104a0447d475a4d1b7cfc6cbf9df180d5e400daab5b037bb26";
    const string Done="windows-v1.done";
    readonly string token=Guid.NewGuid().ToString("N");
    readonly string job, data, backup, runtime;
    string Ready=>Path.Combine(job,"ready");
    string Exe=>Path.Combine(runtime,"Spool.exe");
    int count;
    bool started;
    readonly bool test;
    readonly MemoryStream buffer=new();
    public WindowsBridge(bool isolated){
        test=isolated;
        var apps=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),"moi");
        job=Path.Combine(apps,"SpoolTransfer","data",token);
        data=Path.Combine(test?Program.Checks:Path.Combine(apps,"SpoolNext"),"data");
        backup=data+".before-windows-v1";
        var parent=test?Program.Checks:AppContext.BaseDirectory;
        runtime=Path.Combine(parent,"Spool 2");
        // An older launcher may already own this folder. Leave it and any
        // in-place 2.x update intact when the legacy app is updated again.
        if(Directory.Exists(runtime)){
            Regular(runtime);
            var marker=Path.Combine(runtime,".spool-bridge");
            if(File.Exists(marker)){
                Regular(marker);
                if(File.ReadAllText(marker) is "4f03b8aab826f74d31e76b43a797748af4da1570faebf4f862498d728fc2db10" or "91b0ac4007f28b62eeb3e1e5938e4385306ad44fcd753fe2a5c067e6a327bae4")
                    runtime=Path.Combine(parent,"Spool 2.0.2");
            }
        }
    }
    static void Regular(string path){
        if(File.GetAttributes(path).HasFlag(FileAttributes.ReparsePoint))
            throw new IOException("Unexpected link.");
    }
    static void Extract(string resource,string folder,string? expected=null){
        using var zipped=typeof(WindowsBridge).Assembly.GetManifestResourceStream("Spool."+resource)!;
        if(expected!=null){
            if(Convert.ToHexStringLower(SHA256.HashData(zipped))!=expected)throw new InvalidDataException();
            zipped.Position=0;
        }
        ZipFile.ExtractToDirectory(zipped,folder);
    }
    void Install(){
        // Never unpack over an updated 2.x installation or unrelated folder.
        if(!Directory.Exists(runtime)){
            string stage=runtime+"-"+token;
            try{
                Extract("Runtime",stage,ZipDigest);
                File.WriteAllText(Path.Combine(stage,".spool-bridge"),ZipDigest);
                Directory.Move(stage,runtime);
            }finally{if(Directory.Exists(stage))Directory.Delete(stage,true);}
        }
        Regular(runtime);
        if(File.ReadAllText(Path.Combine(runtime,".spool-bridge"))!=ZipDigest)throw new IOException();
        Regular(Exe);
        using var publisher=WindowsPackage.Publisher();
#pragma warning disable SYSLIB0057
        using var signed=X509Certificate.CreateFromSignedFile(Exe);
#pragma warning restore SYSLIB0057
        if(!publisher.RawData.AsSpan().SequenceEqual(signed.GetRawCertData()))throw new InvalidDataException();
        foreach(var part in new[]{"app.boot","petite.boot","SDL3.dll","content"})Regular(Path.Combine(runtime,part));
    }
    void Launch(){
        if(test){
            File.WriteAllText(Path.Combine(Program.Checks,"result.txt"),"Ready "+File.ReadAllText(Path.Combine(data,Done)));
            Program.Result=0;
            return;
        }
        using var app=Process.Start(new ProcessStartInfo(Exe){WorkingDirectory=runtime,UseShellExecute=false})
            ??throw new IOException();
        if(app.WaitForExit(1500) && app.ExitCode!=0)throw new IOException("Spool 2 could not start.");
    }
    public bool Resume(){
        // A crash between the two folder renames must not lose the old library.
        if(!Directory.Exists(data)&&Directory.Exists(backup)){
            Regular(backup);
            Directory.Move(backup,data);
        }
        if(!File.Exists(Path.Combine(data,Done)))return false;
        Install();
        Launch();
        return true;
    }
    void CheckIdle(){
        if(test)return;
        foreach(var name in new[]{"Spool","next"}){
            foreach(var p in Process.GetProcessesByName(name)){
                using(p){
                    if(p.Id==Environment.ProcessId || p.HasExited)continue;
                    var path=p.MainModule?.FileName;
                    if(path!=null && File.Exists(Path.Combine(Path.GetDirectoryName(path)!,"moipicture.dll")))
                        throw new IOException("Close Spool 2 and try again.");
                }
            }
        }
    }
    static void CopyTree(string from,string to){
        Regular(from);
        Directory.CreateDirectory(to);
        foreach(var item in Directory.EnumerateFileSystemEntries(from)){
            Regular(item);
            var dest=Path.Combine(to,Path.GetFileName(item));
            if(Directory.Exists(item))CopyTree(item,dest);
            else File.Copy(item,dest);
        }
    }
    static Dictionary<string,(long,long)> Inventory(string path){
        var info=new Dictionary<string,(long,long)>();
        void Visit(string item){
            Regular(item);
            if(Directory.Exists(item)){
                foreach(var child in Directory.EnumerateFileSystemEntries(item))Visit(child);
            }else{
                var f=new FileInfo(item);
                info[item]=(f.Length,f.LastWriteTimeUtc.Ticks);
            }
        }
        if(Directory.Exists(path))Visit(path);
        return info;
    }
    Dictionary<string,(long,long)>? before;
    public void Begin(){
        if(started)throw new InvalidOperationException();
        CheckIdle();
        Install();
        if(Directory.Exists(backup)||File.Exists(Path.Combine(data,Done)))throw new IOException();
        Directory.CreateDirectory(job);
        started=true;
        before=Inventory(data);
        Directory.CreateDirectory(Ready);
        if(Directory.Exists(data))CopyTree(data,Ready);
    }
    public void Block(JsonElement msg){
        if(!started)throw new InvalidOperationException();
        var input=msg.GetProperty("part").GetString()!;
        if(input.Length>262144)throw new InvalidDataException();
        buffer.Write(Encoding.UTF8.GetBytes(input));
        if(buffer.Length>67108864)throw new InvalidDataException();
        if(!msg.GetProperty("last").GetBoolean())return;
        if(msg.TryGetProperty("font",out var key)){
            var bytes=Convert.FromBase64String(Encoding.ASCII.GetString(buffer.GetBuffer(),0,(int)buffer.Length));
            var hash=Convert.ToHexStringLower(SHA256.HashData(bytes));
            if(bytes.Length is 0 or >8388608 || hash!=key.GetString())throw new InvalidDataException();
            var path=Path.Combine(Ready,hash+".font");
            if(File.Exists(path)){
                if(!File.ReadAllBytes(path).AsSpan().SequenceEqual(bytes))throw new InvalidDataException();
            }else File.WriteAllBytes(path,bytes);
        }else File.WriteAllBytes(Path.Combine(job,$"{count++}.spool"),buffer.ToArray());
        buffer.SetLength(0);
    }
    public void Finish(JsonElement prefs){
        if(!started||buffer.Length!=0)throw new InvalidDataException();
        var n=prefs[0].GetInt32();
        if(count!=n+(prefs[1].ValueKind==JsonValueKind.False?0:1))throw new InvalidDataException();
        File.WriteAllText(Path.Combine(job,"prefs.json"),prefs.GetRawText());
        var dir=Path.Combine(job,"converter");
        // Use the signed 2.0 host from the pinned archive with the transfer
        // program as its boot file. Never run the user's installation as a converter.
        Extract("Runtime",dir,ZipDigest);
        File.Move(Path.Combine(dir,"Spool.exe"),Path.Combine(dir,"transfer.exe"));
        using(var program=typeof(WindowsBridge).Assembly.GetManifestResourceStream("Spool.Importer")!)
        using(var file=File.Create(Path.Combine(dir,"app.boot")))program.CopyTo(file);
        var spec=new ProcessStartInfo(Path.Combine(dir,"transfer.exe")){
            WorkingDirectory=dir,UseShellExecute=false,CreateNoWindow=true,WindowStyle=ProcessWindowStyle.Hidden};
        spec.Environment["SPOOL_JOB"]=token;
        using var converter=Process.Start(spec)??throw new IOException();
        if(!converter.WaitForExit(180000)){
            converter.Kill(true);
            converter.WaitForExit();
            throw new TimeoutException();
        }
        if(converter.ExitCode!=0||File.ReadAllText(Path.Combine(Ready,Done))!=n.ToString()
            ||!File.Exists(Path.Combine(Ready,"designs.json")))throw new InvalidDataException();
        CheckIdle();
        var now=Inventory(data);
        if(before!.Count!=now.Count||before.Any(kv=>!now.TryGetValue(kv.Key,out var value)||value!=kv.Value))
            throw new IOException("Library changed.");
        Directory.CreateDirectory(Path.GetDirectoryName(data)!);
        bool original=Directory.Exists(data);
        if(original)Directory.Move(data,backup);
        bool installed=false;
        try{
            Directory.Move(Ready,data);
            installed=true;
            Launch();
        }catch{
            if(installed)Directory.Move(data,Ready);
            if(original&&!Directory.Exists(data))Directory.Move(backup,data);
            throw;
        }
    }
    public void Dispose(){
        buffer.Dispose();
        try{if(started && Directory.Exists(job))Directory.Delete(job,true);}catch(IOException){}catch(UnauthorizedAccessException){}
    }
}
