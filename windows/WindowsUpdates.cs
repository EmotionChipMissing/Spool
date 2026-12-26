using System.Net;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;

namespace Spool;

// A separate release asset signs the *whole* portable archive, including the offline UI.
// Trust is scoped to Spool. The public certificate is never added to a Windows trust store.
sealed record WindowsPackage(string Version, long Size, string Sha256, string Signature)
{
    internal const string ZipName="Spool-Windows-x64-signed.zip";
    internal const string ManifestName="Spool-Windows-x64.update.json";
    internal const long Limit=128L*1024*1024;
    internal static readonly string Current=typeof(WindowsPackage).Assembly.GetName().Version!.ToString(3);
    internal static bool Stable(string? s)=>s!=null && Regex.IsMatch(s,@"\A(?:0|[1-9][0-9]{0,4})(?:\.(?:0|[1-9][0-9]{0,4})){2}\z");
    internal static X509Certificate2 Publisher(){
        using var stream=typeof(WindowsPackage).Assembly.GetManifestResourceStream("Spool.Publisher")!;
        using var bytes=new MemoryStream();
        stream.CopyTo(bytes);
        return X509CertificateLoader.LoadCertificate(bytes.ToArray());
    }
    internal byte[] Payload()=>Encoding.ASCII.GetBytes(FormattableString.Invariant(
        $"Spool/Windows/x64/1\n{Version}\n{Size}\n{Sha256}\n"));
    internal void Validate(string installed){
        if(!Stable(Version)||!Stable(installed)||System.Version.Parse(Version)<=System.Version.Parse(installed)
            ||Size is <=0 or >Limit||Sha256==null||!Regex.IsMatch(Sha256,@"\A[a-f0-9]{64}\z")
            ||Signature?.Length!=684)throw new InvalidDataException();
        using var publisher=Publisher();
        using var rsa=publisher.GetRSAPublicKey()!;
        if(!rsa.VerifyData(Payload(),Convert.FromBase64String(Signature),HashAlgorithmName.SHA256,RSASignaturePadding.Pkcs1))
            throw new InvalidDataException("Spool signature mismatch.");
    }
    internal FileStream OpenVerified(string file){
        var input=new FileStream(file,FileMode.Open,FileAccess.Read,FileShare.Read);
        try{
            if(input.Length!=Size||Convert.ToHexStringLower(SHA256.HashData(input))!=Sha256)
                throw new InvalidDataException("ZIP checksum mismatch.");
            input.Position=0;
            return input;
        }catch{input.Dispose();throw;}
    }
}

sealed record ReleaseAsset(string Url,long Size,string Hash);
sealed record WindowsRelease(string Version, ReleaseAsset Zip, ReleaseAsset Manifest)
{
    const string Repo="EmotionChipMissing/Spool";
    internal const string Feed="https://api.github.com/repos/"+Repo+"/releases?per_page=30";
    // Android may be on a different release. Ignore Android-only tags, drafts and previews.
    internal static WindowsRelease? Latest(byte[] json,string current){
        using var data=JsonDocument.Parse(json);
        WindowsRelease? best=null;
        foreach(var release in data.RootElement.EnumerateArray()){
            if(release.GetProperty("draft").GetBoolean()||release.GetProperty("prerelease").GetBoolean())continue;
            string tag=release.GetProperty("tag_name").GetString()??"";
            if(!tag.StartsWith('v'))continue;
            string v=tag.EndsWith("-windows",StringComparison.Ordinal)?tag[1..^8]:tag[1..];
            if(!WindowsPackage.Stable(v)||System.Version.Parse(v)<=System.Version.Parse(best?.Version??current))continue;
            var assets=release.GetProperty("assets").EnumerateArray().ToArray();
            if(!assets.Any(a=>a.GetProperty("name").GetString()==WindowsPackage.ManifestName))continue;
            ReleaseAsset Asset(string name,long limit){
                var a=assets.Single(a=>a.GetProperty("name").GetString()==name);
                var url=$"https://github.com/{Repo}/releases/download/{tag}/{name}";
                var digest=a.GetProperty("digest").GetString()??"";
                long size=a.GetProperty("size").GetInt64();
                if(a.GetProperty("state").GetString()!="uploaded"||size<=0||size>limit
                    ||a.GetProperty("browser_download_url").GetString()!=url
                    ||!Regex.IsMatch(digest,@"\Asha256:[a-f0-9]{64}\z"))throw new InvalidDataException();
                return new(url,size,digest[7..]);
            }
            best=new(v,Asset(WindowsPackage.ZipName,WindowsPackage.Limit),Asset(WindowsPackage.ManifestName,8192));
        }
        return best;
    }
    internal WindowsPackage ReadManifest(byte[] bytes,string current){
        if(bytes.Length!=Manifest.Size||Convert.ToHexStringLower(SHA256.HashData(bytes))!=Manifest.Hash)
            throw new InvalidDataException();
        var package=JsonSerializer.Deserialize<WindowsPackage>(bytes)??throw new InvalidDataException();
        package.Validate(current);
        if(package.Version!=Version||package.Size!=Zip.Size||package.Sha256!=Zip.Hash)throw new InvalidDataException();
        return package;
    }
}

sealed class WindowsUpdates
{
    internal static string Cache { get; set; }=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Spool","Updates");
    static readonly HttpClient Http=new(new HttpClientHandler{AllowAutoRedirect=false,UseCookies=false}){
        Timeout=TimeSpan.FromSeconds(45),DefaultRequestHeaders={{"User-Agent","Spool-Windows"},{"Accept","application/vnd.github+json"}}
    };
    [ComImport,Guid("DCB00008-570F-4A9B-8D69-199FDBA5723B"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface ICost { void GetCost(out uint cost,IntPtr destination); }
    internal static bool Unmetered(){
        try{
            var network=Activator.CreateInstance(Type.GetTypeFromCLSID(new("DCB00C01-570F-4A9B-8D69-199FDBA5723B"),true)!)!;
            try{((ICost)network).GetCost(out var cost,IntPtr.Zero);return cost==1;}
            finally{Marshal.ReleaseComObject(network);}
        }catch{return false;} // Unknown, roaming or limited connections require a user download.
    }
    internal static bool AllowedRedirect(Uri url)=>url.Scheme=="https"&&url.IsDefaultPort&&url.UserInfo.Length==0&&
        url.Host is "release-assets.githubusercontent.com" or "objects.githubusercontent.com" or "github-releases.githubusercontent.com";
    static async Task Fetch(string url,Stream destination,long limit,long? exact,CancellationToken cancel,IProgress<int>? progress=null){
        Uri uri=new(url);
        for(int hops=0;hops<5;hops++){
            using var response=await Http.GetAsync(uri,HttpCompletionOption.ResponseHeadersRead,cancel);
            if((int)response.StatusCode is 301 or 302 or 303 or 307 or 308){
                if(response.Headers.Location is not Uri next||!next.IsAbsoluteUri||!AllowedRedirect(next))throw new InvalidDataException();
                uri=next;
                continue;
            }
            response.EnsureSuccessStatusCode();
            if(response.StatusCode!=HttpStatusCode.OK||response.Content.Headers.ContentLength>limit)throw new InvalidDataException();
            await using var source=await response.Content.ReadAsStreamAsync(cancel);
            var buffer=new byte[65536];
            long total=0; int last=-1;
            while(true){
                var n=await source.ReadAsync(buffer,cancel);
                if(n==0)break;
                total+=n;
                if(total>limit)throw new InvalidDataException();
                await destination.WriteAsync(buffer.AsMemory(0,n),cancel);
                int percent=(int)(total*100/limit);
                if(last!=percent){last=percent;progress?.Report(percent);}
            }
            if(exact.HasValue&&total!=exact)throw new InvalidDataException();
            return;
        }
        throw new InvalidDataException();
    }

    WindowsRelease? release;
    WindowsPackage? pending;
    readonly string current,cache;
    internal WindowsUpdates(string? installed=null,string? directory=null){
        current=installed??WindowsPackage.Current;
        cache=directory??Cache;
    }
    string Archive(WindowsPackage pkg)=>Path.Combine(cache,pkg.Sha256+".zip");
    string Record=>Path.Combine(cache,"ready.json");
    internal WindowsPackage? Ready(){
        try{
            if(!File.Exists(Record)||new FileInfo(Record).Length>8192)return null;
            var pkg=JsonSerializer.Deserialize<WindowsPackage>(File.ReadAllBytes(Record))!;
            pkg.Validate(current);
            using var file=pkg.OpenVerified(Archive(pkg));
            return pkg;
        }catch{return null;}
    }
    internal async Task<object?> Check(CancellationToken token){
        using var timeout=CancellationTokenSource.CreateLinkedTokenSource(token);
        timeout.CancelAfter(TimeSpan.FromSeconds(35));
        using var buffer=new MemoryStream();
        release=null; pending=null;
        await Fetch(WindowsRelease.Feed,buffer,4*1024*1024,null,timeout.Token);
        var found=WindowsRelease.Latest(buffer.ToArray(),current);
        if(found==null)return null;
        buffer.SetLength(0);
        await Fetch(found.Manifest.Url,buffer,found.Manifest.Size,found.Manifest.Size,timeout.Token);
        var pkg=found.ReadManifest(buffer.ToArray(),current);
        var ready=Ready()==pkg;
        release=found;pending=pkg;
        return new{pkg.Version,pkg.Size,ready,unmetered=Unmetered()};
    }
    internal async Task Download(IProgress<int> progress,bool automatic,CancellationToken token){
        if(pending is not WindowsPackage pkg||release is not WindowsRelease target)throw new InvalidOperationException();
        if(automatic&&!Unmetered())throw new OperationCanceledException();
        Directory.CreateDirectory(cache);
        using var timeout=CancellationTokenSource.CreateLinkedTokenSource(token);
        timeout.CancelAfter(TimeSpan.FromMinutes(12));
        string part=Path.Combine(cache,Guid.NewGuid().ToString("N")+".part");
        try{
            await using(var file=new FileStream(part,FileMode.CreateNew,FileAccess.Write,FileShare.None,65536,true))
                await Fetch(target.Zip.Url,file,pkg.Size,pkg.Size,timeout.Token,progress);
            using(pkg.OpenVerified(part)){}
            timeout.Token.ThrowIfCancellationRequested();
            File.Move(part,Archive(pkg),true);
            File.WriteAllBytes(part,JsonSerializer.SerializeToUtf8Bytes(pkg));
            File.Move(part,Record,true);
        }finally{File.Delete(part);}
    }
    internal (WindowsPackage Package,FileStream File) ForInstall(string expected){
        if(!File.Exists(Record)||new FileInfo(Record).Length>8192)throw new InvalidDataException();
        var pkg=JsonSerializer.Deserialize<WindowsPackage>(File.ReadAllBytes(Record))??throw new InvalidDataException();
        pkg.Validate(current);
        if(pkg.Version!=expected)throw new InvalidDataException();
        return (pkg,pkg.OpenVerified(Archive(pkg)));
    }
}
