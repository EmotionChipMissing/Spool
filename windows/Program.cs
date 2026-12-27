using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;
using System.Text.Json;

namespace Spool;

static class Program
{
    internal static readonly string Checks=Path.Combine(Path.GetTempPath(),"Spool-Windows-checks");
    internal static bool Test;
    internal static int Result;
    [STAThread] static int Main(string[] args)
    {
        if(args is ["--apply-update"])return UpdateInstaller.RunWorker();
        bool isolated=args is ["--bridge-test"];
        Test=isolated||args.Contains("--self-test");
        ApplicationConfiguration.Initialize();
        try{
            if(Test){
                Directory.CreateDirectory(Checks);
                Result=1;
                File.WriteAllText(Path.Combine(Checks,"result.txt"),"Checks incomplete");
                Printing.Verify();
            }
            if(!Test)_=Task.Run(UpdateInstaller.CleanCache);
            bool migrate=isolated||(!Test&&!args.Contains("--legacy"));
            using var gate=new Mutex(true,isolated?null:@"Local\Spool-Windows-Upgrade-1",out var first);
            if(!Test&&!first){MessageBox.Show("Spool is already open.","Spool");return 0;}
            using var bridge=migrate?new WindowsBridge(isolated):null;
            bool failed=false;
            if(bridge!=null){
                try{if(bridge.Resume())return 0;}
                catch when(!isolated){failed=true;}
            }
            Application.Run(new Studio(failed?null:bridge,failed));
        }catch(Exception e){Fail(e);}
        return Result;
    }
    internal static void Fail(Exception e){
        Result=1;
        if(Test) File.WriteAllText(Path.Combine(Checks,"result.txt"),e.ToString());
        else MessageBox.Show("Could not start Spool. Check that the web folder is next to Spool.exe and Microsoft Edge WebView2 Runtime is installed.\n\n"+e.Message,"Spool");
    }
}
sealed class Studio:Form
{
    const string Origin="https://spool.local";
    readonly WebView2 browser=new(){Dock=DockStyle.Fill};
    static readonly JsonSerializerOptions serializer=new(){PropertyNamingPolicy=JsonNamingPolicy.CamelCase};
    List<Target> targets=[];
    CancellationTokenSource? active;
    readonly WindowsUpdates updates=new();
    CancellationTokenSource? updateTask;
    bool modified,updating,allowExit;
    CoreWebView2 Core=>browser.CoreWebView2;
    readonly WindowsBridge? bridge;
    readonly bool failed;
    public Studio(WindowsBridge? transfer,bool startupFailed){
        bridge=transfer;
        failed=startupFailed;
        Text="Spool"; BackColor=Color.FromArgb(249,248,253);
        Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);
        MinimumSize=new Size(940,650);
        var bounds=Screen.PrimaryScreen!.WorkingArea;
        ClientSize=new Size(Math.Min(1392,bounds.Width-70), Math.Min(900,bounds.Height-85));
        StartPosition=FormStartPosition.CenterScreen;
        if(Program.Test){Opacity=0; ClientSize=new Size(1280,828);ShowInTaskbar=false;}
        Controls.Add(browser);
        DpiChanged+=(_,e)=>ScaleBrowser(e.DeviceDpiNew);
        Shown+=Initialize;
        FormClosed+=(_,_)=>updateTask?.Cancel();
        FormClosing+=(_,e)=>{
            if(Program.Test||allowExit)return;
            if(updating){e.Cancel=true;return;}
            if(active!=null){e.Cancel=true;MessageBox.Show(this,"Wait for the current label to finish or stop the batch.","Spool");}
            else if(modified && MessageBox.Show(this,"Close Spool and keep your draft for next time?","Spool",MessageBoxButtons.YesNo,
                    MessageBoxIcon.Question,MessageBoxDefaultButton.Button2)!=DialogResult.Yes)e.Cancel=true;
        };
    }
    void ScaleBrowser(int dpi){
        if(browser.CoreWebView2!=null)
            browser.ZoomFactor=Math.Min(1,Math.Max(.50,ClientSize.Width*96.0/(dpi*920)));
    }
    async void Initialize(object? sender,EventArgs args){
        try {
            var path=Path.Combine(AppContext.BaseDirectory,"web");
            if(!File.Exists(Path.Combine(path,"index.html")))throw new FileNotFoundException("Missing desktop interface.");
            var profile=Program.Test ? Path.Combine(Program.Checks,"Isolated") :
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Spool","Desktop");
            var env=await CoreWebView2Environment.CreateAsync(null,profile);
            await browser.EnsureCoreWebView2Async(env);
            ScaleBrowser(DeviceDpi);
            Resize+=(_,_)=>{if(WindowState!=FormWindowState.Minimized)ScaleBrowser(DeviceDpi);};
            Core.Settings.AreDevToolsEnabled=false;
            Core.Settings.AreDefaultContextMenusEnabled=false;
            Core.Settings.AreBrowserAcceleratorKeysEnabled=false;
            Core.Settings.IsZoomControlEnabled=false;
            Core.Settings.IsStatusBarEnabled=false;
            Core.Settings.AreHostObjectsAllowed=false;
            Core.SetVirtualHostNameToFolderMapping("spool.local",path,CoreWebView2HostResourceAccessKind.DenyCors);
            Core.NavigationStarting+=(_,e)=>e.Cancel=e.Uri!=Origin+"/index.html";
            Core.NewWindowRequested+=(_,e)=>e.Handled=true;
            Core.PermissionRequested+=(_,e)=>e.State=CoreWebView2PermissionState.Deny;
            Core.WebMessageReceived+=Message;
            Core.Navigate(Origin+"/index.html");
        } catch(Exception e){Program.Fail(e);Close();}
    }
    void Post(object message){
        if(!IsDisposed&&!Disposing&&!allowExit&&browser.CoreWebView2!=null)Core.PostWebMessageAsJson(JsonSerializer.Serialize(message,serializer));
    }
    async void Message(object? sender,CoreWebView2WebMessageReceivedEventArgs args){
        if(args.Source!=Origin+"/index.html")return;
        int id=-1;
        try{
            using var json=JsonDocument.Parse(args.WebMessageAsJson);
            var msg=json.RootElement;
            id=msg.GetProperty("id").GetInt32();
            void Reply(object? value)=>Post(new{id,value});
            if(updating)throw new InvalidOperationException();
            switch(msg.GetProperty("op").GetString()){
                case "init": Reply(new{models=Profile.Models,test=Program.Test&&bridge==null,
                    migrate=bridge!=null,failed,version=WindowsPackage.Current});break;
                case "bridgeBegin" when bridge!=null:
                case "bridgeBlock" when bridge!=null:
                case "bridgeFinish" when bridge!=null:
                    if(active!=null||modified||updateTask!=null)throw new InvalidOperationException();
                    updating=true;
                    try{
                        switch(msg.GetProperty("op").GetString()){
                            case "bridgeBegin":await Task.Run(bridge.Begin);break;
                            case "bridgeBlock":bridge.Block(msg);break;
                            default:
                                await Task.Run(()=>bridge.Finish(msg.GetProperty("prefs")));
                                allowExit=true;
                                Close();
                                return;
                        }
                        Reply(true);
                    }catch(Exception e) when(Program.Test){Program.Fail(e);Close();}
                    finally{updating=false;}
                    break;
                case "update":
                    if(Program.Test||updating||updateTask!=null)throw new InvalidOperationException();
                    var command=msg.GetProperty("command").GetString();
                    updateTask=new();
                    try{
                        var cancel=updateTask.Token;
                        switch(command){
                            case "cached":
                                var cache=await Task.Run(updates.Ready,cancel);
                                Reply(cache==null?null:new{cache.Version,cache.Size,ready=true});break;
                            case "check":
                                Reply(await Task.Run(()=>updates.Check(cancel),cancel));break;
                            case "download":
                                var auto=msg.GetProperty("automatic").GetBoolean();
                                var progress=new Progress<int>(n=>Post(new{updateProgress=n}));
                                await Task.Run(()=>updates.Download(progress,auto,cancel),cancel);
                                Reply(true);break;
                            case "install":
                                if(active!=null||modified)throw new InvalidOperationException();
                                updating=true;
                                try{
                                    await UpdateInstaller.Start(msg.GetProperty("version").GetString()!,msg.GetProperty("fa").GetBoolean());
                                    allowExit=true;
                                    Close();
                                }catch{updating=false;throw;}
                                break;
                            default:throw new InvalidOperationException();
                        }
                    }catch(Exception e){
                        Post(new{id,error=e is InvalidDataException or System.Security.Cryptography.CryptographicException or JsonException or FormatException?"verification":command=="install"?"install":"network"});
                    }finally{updateTask.Dispose();updateTask=null;}
                    break;
                case "cancelUpdate":updateTask?.Cancel();Reply(true);break;
                case "dirty": modified=msg.GetProperty("value").GetBoolean();Reply(true);break;
                case "list":
                    targets=await Task.Run(Printing.List);
                    Reply(targets.Select(t=>new{key=TargetKey(t),name=t.Name,kind=t.Kind,model=t.Model}));break;
                case "checkConnection":
                    if(Program.Test||active!=null)throw new InvalidOperationException("Connection check unavailable.");
                    var device=targets.Single(t=>TargetKey(t)==msg.GetProperty("target").GetString());
                    active=new();
                    try{Reply(await Task.Run(()=>Printing.Check(device,active.Token)));}
                    finally{active.Dispose();active=null;}
                    break;
                case "stop": active?.Cancel();Reply(true);break;
                case "print":
                    if(Program.Test || active!=null)throw new InvalidOperationException("Printing unavailable.");
                    var endpoint=targets.Single(t=>TargetKey(t)==msg.GetProperty("target").GetString());
                    if(endpoint.Name!=msg.GetProperty("name").GetString())throw new Exception("Select the printer again.");
                    var profile=Model(msg);
                    var batch=profile.Prepare(endpoint.Model,msg.GetProperty("jobs"));
                    int sent=0;
                    active=new();
                    try{
                        var status=new Progress<int>(n=>Post(new{progress=n}));
                        await Task.Run(()=>Printing.Send(endpoint,batch,n=>{sent=n; ((IProgress<int>)status).Report(n);},active.Token));
                    }catch(OperationCanceledException){}
                    catch(Exception ex) when (active.IsCancellationRequested){ System.Diagnostics.Debug.WriteLine(ex.Message); }
                    catch(Exception ex){throw new IOException($"Completed transfers {sent} / {batch.Count}. {ex.Message} Check the printer before retrying.");}
                    finally { active.Dispose();active=null; }
                    Reply(sent);break;
                case "project":{
                    var data=msg.GetProperty("data").GetString()??"";
                    if(System.Text.Encoding.UTF8.GetByteCount(data)>67108864||!data.StartsWith("[\"Spool\",1,"))throw new InvalidDataException("Invalid Spool file");
                    if(Program.Test){File.WriteAllText(Path.Combine(Program.Checks,"proof.spool"),data); Reply(true);break;}
                    using var save=new SaveFileDialog{Filter="Spool project or library|*.spool",DefaultExt="spool",FileName=msg.GetProperty("all").GetBoolean()?"Spool-library.spool":"Label.spool"};
                    if(save.ShowDialog(this)!=DialogResult.OK){Reply(false);break;}
                    var path=save.FileName;
                    if(!Path.GetExtension(path).Equals(".spool",StringComparison.OrdinalIgnoreCase))throw new InvalidDataException("Choose a .spool file");
                    var temp=path+"."+Guid.NewGuid().ToString("N")+".tmp";
                    try{await File.WriteAllTextAsync(temp,data);File.Move(temp,path,true);}
                    finally{File.Delete(temp);}
                    Reply(true);break;
                }
                case "png":
                    var bytes=msg.GetProperty("data").GetBytesFromBase64();
                    if(bytes.Length>8*1024*1024||!bytes.AsSpan().StartsWith(new byte[]{137,80,78,71,13,10,26,10}))throw new InvalidDataException("Invalid PNG.");
                    if(Program.Test){
                        string testName=msg.TryGetProperty("sample",out var sample)?sample.GetString()!:"proof";
                        if(!System.Text.RegularExpressions.Regex.IsMatch(testName,"^[a-zA-Z0-9-]{1,48}$"))throw new InvalidDataException();
                        File.WriteAllBytes(Path.Combine(Program.Checks,testName+".png"),bytes);
                    }
                    else{
                        using SaveFileDialog dialog=new(){Filter="PNG image|*.png",FileName="Spool-label.png",DefaultExt="png"};
                        if(dialog.ShowDialog(this)!=DialogResult.OK){Reply(false);break;}
                        File.WriteAllBytes(dialog.FileName,bytes);
                    }
                    Reply(true);break;
                case "testJob" when Program.Test:
                    var packets=Model(msg).Prepare(msg.GetProperty("match").GetString()!,msg.GetProperty("jobs"));
                    if(msg.TryGetProperty("imageTest",out _) && packets.Count==1)
                        File.WriteAllBytes(Path.Combine(Program.Checks,"image-test.bin"),packets[0]);
                    Reply(packets.Select(p=>new{bytes=p.Length,checksum=Convert.ToHexString(System.Security.Cryptography.SHA256.HashData(p))}));break;
                case "capture" when Program.Test:
                    if(msg.TryGetProperty("size",out var size))ClientSize=new Size(size[0].GetInt32(),size[1].GetInt32());
                    await Task.Delay(msg.TryGetProperty("delay",out var delay)?Math.Clamp(delay.GetInt32(),0,1500):420);
                    var file=Path.GetFileName(msg.GetProperty("name").GetString())+".png";
                    using(var stream=File.Create(Path.Combine(Program.Checks,file)))
                        await Core.CapturePreviewAsync(CoreWebView2CapturePreviewImageFormat.Png,stream);
                    Reply(true);break;
                case "done" when Program.Test:
                    Program.Result=msg.GetProperty("ok").GetBoolean()?0:1;
                    File.WriteAllText(Path.Combine(Program.Checks,"result.txt"),msg.GetProperty("report").GetString());
                    Close();break;
            }
        }catch(Exception e){Post(new{id,error=e.Message});}
    }
    static string TargetKey(Target t)=>Convert.ToHexString(System.Security.Cryptography.SHA256.HashData(System.Text.Encoding.UTF8.GetBytes(t.Id)));
    static Profile Model(JsonElement msg)=>Profile.Models.Single(p=>p.Id==msg.GetProperty("model").GetString());
}
