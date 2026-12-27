using System.Diagnostics;
using System.IO.Compression;
using System.Text.Json;
using Spool;

static class UpdateTests
{
    static void Check(bool success,string what){
        if(!success)throw new Exception(what);
        Console.WriteLine("PASS "+what);
    }
    static void Reject(Action action,string what){
        try{action();}catch(InvalidDataException){Check(true,what);return;}
        throw new Exception(what);
    }
    static void Offline(){
        Check(WindowsPackage.Stable("1.13.0")&&!WindowsPackage.Stable("01.1.3")&&!WindowsPackage.Stable("1.13.0-rc"),"Stable three-part versions");
        Check(WindowsUpdates.AllowedRedirect(new("https://release-assets.githubusercontent.com/file"))
            &&!WindowsUpdates.AllowedRedirect(new("http://release-assets.githubusercontent.com/file"))
            &&!WindowsUpdates.AllowedRedirect(new("https://unrelated.example/file")),"HTTPS asset redirects only");
        var hash=new string('a',64);
        object Release(string tag,bool preview=false,bool draft=false,bool foreign=false){
            var destination=foreign?"someone-else":"EmotionChipMissing";
            var assets=new[]{WindowsPackage.ManifestName,WindowsPackage.ZipName}.Select(name=>new{
                name,size=200,digest="sha256:"+hash,state="uploaded",
                browser_download_url=$"https://github.com/{destination}/Spool/releases/download/{tag}/{name}"
            });
            return new{tag_name=tag,prerelease=preview,draft,assets};
        }
        var feed=JsonSerializer.SerializeToUtf8Bytes(new object[]{
            Release("v1.13.1",true),Release("v2.0.0",draft:true),Release("v1.13.0-windows"),Release("v1.9.9"),
            new{draft=false,prerelease=false,tag_name="v1.15.0",assets=Array.Empty<object>()}
        });
        Check(WindowsRelease.Latest(feed,"1.12.2")?.Version=="1.13.0","Windows release selection");
        Check(WindowsRelease.Latest(feed,"1.13.0")==null,"No repeat or downgrade");
        Reject(()=>WindowsRelease.Latest(JsonSerializer.SerializeToUtf8Bytes(new[]{Release("v1.14.0",foreign:true)}),"1.13.0"),"Reject foreign asset URL");
        var forged=new WindowsPackage("1.13.0",10,hash,Convert.ToBase64String(new byte[512]));
        Reject(()=>forged.Validate("1.12.2"),"Reject wrong signature");
        Reject(()=>forged.Validate("1.13.0"),"Reject same version");
        Reject(()=>(forged with{Size=WindowsPackage.Limit+1}).Validate("1.12.2"),"Reject oversized download");
        var location=Directory.CreateTempSubdirectory("SpoolChecks-").FullName;
        var work=Path.Combine(location,"staging");
        var stage=Path.Combine(work,"new");
        Directory.CreateDirectory(stage);
        string original=Path.Combine(location,"README.md"),added=Path.Combine(location,"LICENSE");
        File.WriteAllText(original,"old");
        Reject(()=>forged.OpenVerified(original),"Reject damaged cached package");
        foreach(string path in new[]{"Spool/web/../escape","other/Spool.exe","Spool/start.cmd","Spool/web/unsafe:stream"}){
            using var buffer=new MemoryStream();
            using(var zip=new ZipArchive(buffer,ZipArchiveMode.Create,true))zip.CreateEntry(path);
            buffer.Position=0;
            Reject(()=>UpdateInstaller.Extract(buffer,stage,location),"Reject unsafe ZIP path "+path);
        }
        void Prepare(){
            File.WriteAllText(Path.Combine(stage,"README.md"),"new");
            File.WriteAllText(Path.Combine(stage,"LICENSE"),"test");
        }
        Prepare();
        try{UpdateInstaller.ReplaceFiles(location,work,["README.md","LICENSE"],()=>throw new IOException("Launch failed"));}
        catch(IOException){}
        Check(File.ReadAllText(original)=="old"&&!File.Exists(added),"Launch failure rolls back old and newly added files");
        Prepare();
        File.WriteAllText(added,"original license");
        using(var locked=File.Open(added,FileMode.Open,FileAccess.Read,FileShare.None)){
            try{UpdateInstaller.ReplaceFiles(location,work,["README.md","LICENSE"],()=>{});}
            catch(IOException){}
        }
        Check(File.ReadAllText(original)=="old"&&File.ReadAllText(added)=="original license","Locked file rolls back earlier replacements");
        File.Delete(original);File.Delete(added);File.Delete(Path.Combine(stage,"LICENSE"));
        Directory.Delete(stage);Directory.Delete(Path.Combine(work,"old"));Directory.Delete(work);Directory.Delete(location);
    }

    // Only the disposable test host is replaced. Its restarted app uses the isolated
    // WebView profile and cannot print or touch the real label library.
    static async Task<int> Main(string[] args){
        if(args.Length==0){Offline();return 0;}
        var directory=Path.GetFullPath(AppContext.BaseDirectory).TrimEnd('\\');
        var root=Directory.GetParent(directory)!.FullName;
        if(!Path.GetFileName(root).StartsWith("SpoolUpgradeTest-")||!File.Exists(Path.Combine(root,"test.marker")))
            throw new InvalidOperationException("Run the upgrade in a disposable test folder.");
        WindowsUpdates.Cache=Path.Combine(root,"cache");
        if(args is ["--apply-update"]){
            var code=UpdateInstaller.RunWorker(file=>{
                var mode=File.Exists(Path.Combine(root,"bridge.marker"))?"--bridge-test":"--self-test";
                using var app=Process.Start(new ProcessStartInfo(file,mode){
                    WorkingDirectory=Path.GetDirectoryName(file)!,UseShellExecute=false,CreateNoWindow=true
                })!;
                File.WriteAllText(Path.Combine(root,"restarted"),app.Id.ToString());
            });
            File.WriteAllText(Path.Combine(root,"worker.result"),code.ToString());
            return code;
        }
        if(args[0]=="--live"){
            var updates=new WindowsUpdates();
            Check(await updates.Check(CancellationToken.None)!=null,"Live Windows update found");
            await updates.Download(new Progress<int>(),false,CancellationToken.None);
        }
        var pkg=new WindowsUpdates().Ready()??throw new InvalidDataException("No verified cache");
        if(File.Exists(Path.Combine(root,"bridge.marker")))
            Check(WindowsPackage.Current=="1.14.1" && pkg.Version=="1.14.2","1.14.1 selected the bridge");
        Reject(()=>(pkg with {Version="8.0.0"}).Validate("1.12.2"),"Version bound to signature");
        Reject(()=>(pkg with {Sha256=new string('0',64)}).Validate("1.12.2"),"Digest bound to signature");
        Console.WriteLine("Automatic downloads allowed on this connection: "+WindowsUpdates.Unmetered());
        await UpdateInstaller.Start(pkg.Version,false);
        return 0;
    }
}
