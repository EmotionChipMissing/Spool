#define NOMINMAX
#include <winsock2.h>
#include <windows.h>
#include <winspool.h>
#include <winrt/Windows.Foundation.Collections.h>
#include <winrt/Windows.Networking.Connectivity.h>
#include <winrt/Windows.Security.Cryptography.h>
#include <winrt/Windows.Graphics.Imaging.h>
#include <winrt/Windows.Storage.h>
#include <winrt/Windows.Storage.Streams.h>
#include <atomic>
#include <mutex>
#include <thread>
#include <vector>
#include <deque>
#include <condition_variable>
#include "moi_plugin.h"
#include "moi_service.h"
static Sint64 channel_id;
static SDL_Window *primary;
static void initKeys(SDL_Window *w) {
    primary = w;
#if defined(__linux__)
    // Moi 2.12 only embeds the Windows and Android application icons.
    const char *base = SDL_GetBasePath();
    char *path = NULL;
    if (w && base && SDL_asprintf(&path, "%scontent/Spool.png", base) >= 0) {
        SDL_Surface *icon = SDL_LoadPNG(path);
        SDL_free(path);
        if (icon) {
            SDL_SetWindowIcon(w, icon);
            SDL_DestroySurface(icon);
        }
    }
#endif
}
static bool shortcut(const SDL_Event *e) {
    if(!channel_id || !primary) return false;
    if (e->type==SDL_EVENT_WINDOW_FOCUS_LOST || (e->type==SDL_EVENT_KEY_UP && (e->key.key==SDLK_LALT || e->key.key==SDLK_RALT)))
        moi_service_emit(channel_id,"modifier","released");
    if(SDL_GetKeyboardFocus()!=primary || SDL_TextInputActive(primary)) return false;
    if(e->type==SDL_EVENT_KEY_DOWN && e->key.key==SDLK_LALT && !e->key.repeat)
        moi_service_emit(channel_id,"modifier","alt");
    if(e->type!=SDL_EVENT_KEY_DOWN || e->key.windowID!=SDL_GetWindowID(primary)) return false;
    SDL_Keymod mod=e->key.mod;
    if(mod & (SDL_KMOD_ALT|SDL_KMOD_GUI)) return false;
    const char *action=NULL;
    if(mod & SDL_KMOD_CTRL) {
        if(e->key.repeat) return false;
        switch(e->key.key) {
            case SDLK_K: action="palette"; break;
            case SDLK_S: action="save"; break;
            case SDLK_P: action="preview"; break;
            case SDLK_D: action="copy"; break;
            case SDLK_Z: action=(mod&SDL_KMOD_SHIFT)?"redo":"undo"; break;
            case SDLK_Y: action="redo"; break;
            case SDLK_F: action="search"; break;
            case SDLK_N: action="new"; break;
        }
    } else {
        bool large=(mod & SDL_KMOD_SHIFT)!=0;
        switch(e->key.key) {
            case SDLK_LEFT: action=large?"left10":"left"; break;
            case SDLK_RIGHT: action=large?"right10":"right"; break;
            case SDLK_UP: action=large?"up10":"up"; break;
            case SDLK_DOWN: action=large?"down10":"down"; break;
            case SDLK_DELETE: action="delete"; break;
        }
    }
    return action && moi_service_emit(channel_id,"key",action);
}
// Shared with the Windows service via tool/host.ps1. No discovery, DNS or retries.
#ifdef _WIN32
typedef SOCKET PrintSocket;
typedef int OptionSize;
#define CLOSE_PRINT_SOCKET closesocket
#else
#include <netinet/in.h>
#include <poll.h>
#include <errno.h>
#include <unistd.h>
typedef int PrintSocket;
typedef socklen_t OptionSize;
#define CLOSE_PRINT_SOCKET close
#endif
typedef bool (*Stopped)(void *,Sint64);
static bool streamJob(const char *data,int n,Uint64 until,Stopped stopped,void *owner,Sint64 id){
    if(n<4 || n>65536)return false;
    struct sockaddr_in dst;
    SDL_zero(dst);
    dst.sin_family=AF_INET;
    dst.sin_port=htons(9100);
    SDL_memcpy(&dst.sin_addr,data,4);
#ifdef _WIN32
    PrintSocket fd=socket(AF_INET,SOCK_STREAM,IPPROTO_TCP);
    if(fd==INVALID_SOCKET)return false;
    u_long nonblocking=1;
    if(ioctlsocket(fd,FIONBIO,&nonblocking)){closesocket(fd);return false;}
#else
    PrintSocket fd=socket(AF_INET,SOCK_STREAM|SOCK_NONBLOCK|SOCK_CLOEXEC,IPPROTO_TCP);
    if(fd<0)return false;
#endif
    bool ok=false;
    int pos=4;
    int r=connect(fd,(struct sockaddr*)&dst,sizeof dst);
#ifdef _WIN32
    bool pending=r==0 || WSAGetLastError()==WSAEWOULDBLOCK;
#else
    bool pending=r==0 || errno==EINPROGRESS;
#endif
    Uint64 limit=SDL_GetTicks()+4000;
    while(pending && !stopped(owner,id) && SDL_GetTicks()<until && SDL_GetTicks()<limit){
#ifdef _WIN32
        WSAPOLLFD poller={fd,POLLWRNORM,0};
        r=WSAPoll(&poller,1,50);
#else
        struct pollfd poller={fd,POLLOUT,0};
        r=poll(&poller,1,50);
        if(r<0 && errno==EINTR)continue;
#endif
        if(r<0 || (poller.revents&(POLLHUP|POLLERR|POLLNVAL)))break;
        if(!r)continue;
        int err=0;
        OptionSize len=sizeof err;
        if(getsockopt(fd,SOL_SOCKET,SO_ERROR,(char*)&err,&len) || err || stopped(owner,id))break;
        if(n==4){ok=true;break;}
#ifdef _WIN32
        r=send(fd,data+pos,n-pos,0);
        if(r<0 && WSAGetLastError()==WSAEWOULDBLOCK)continue;
#else
        r=(int)send(fd,data+pos,n-pos,MSG_NOSIGNAL);
        if(r<0 && (errno==EAGAIN || errno==EINTR))continue;
#endif
        if(r<=0)break;
        pos+=r;
        if(pos==n){ok=true;break;}
        limit=until;
    }
    CLOSE_PRINT_SOCKET(fd);
    return ok;
}
#undef CLOSE_PRINT_SOCKET

using namespace std;
namespace {
struct Job { Sint64 id; string name,data; Uint64 until; };
struct Driver {
    HMODULE dll=LoadLibraryExW(L"winspool.drv",nullptr,LOAD_LIBRARY_SEARCH_SYSTEM32);
    ~Driver(){ if(dll) FreeLibrary(dll); }
#define PROC(f) auto f=(decltype(&::f))GetProcAddress(dll,#f); if(!f) return false
    bool listRows(string& result) {
        if(!dll) return false;
        PROC(EnumPrintersW);
        DWORD flags=PRINTER_ENUM_LOCAL|PRINTER_ENUM_CONNECTIONS,n=0,count=0;
        EnumPrintersW(flags,nullptr,4,nullptr,0,&n,&count);
        if(!n) return true;
        vector<BYTE> rows(n);
        if(!EnumPrintersW(flags,nullptr,4,rows.data(),n,&n,&count)) return false;
        for(DWORD i=0;i<count;i++){
            auto row=((PRINTER_INFO_4W*)rows.data())[i];
            string s=winrt::to_string(row.pPrinterName);
            if(!s.empty() && s.find_first_of("\r\n")==string::npos) result+=s+"\n";
        }
        return true;
    }
    bool queue(const Job& j,const atomic<Sint64>& cancelled) {
        if(!dll) return false;
        PROC(OpenPrinterW); PROC(GetPrinterW); PROC(ClosePrinter);
        PROC(StartDocPrinterW); PROC(WritePrinter); PROC(EndDocPrinter); PROC(AbortPrinter);
        PROC(StartPagePrinter); PROC(EndPagePrinter);
        auto p=j.data.find('\n');
        if(!p||p==string::npos) return false;
        auto name=j.data.substr(0,p);
        string rows;
        if(!listRows(rows) || ("\n"+rows).find("\n"+name+"\n")==string::npos) return false;
        wstring device=winrt::to_hstring(name).c_str();
        HANDLE h;
        if(!OpenPrinterW(device.data(),&h,nullptr))return false;
        bool ok=[&] {
            DWORD n=0; GetPrinterW(h,2,nullptr,0,&n);
            if(!n) return false;
            vector<BYTE> b(n);
            if(!GetPrinterW(h,2,b.data(),n,&n))return false;
            auto info=(PRINTER_INFO_2W*)b.data();
            if(info->Status & (PRINTER_STATUS_OFFLINE|PRINTER_STATUS_PAUSED|PRINTER_STATUS_ERROR|PRINTER_STATUS_NOT_AVAILABLE|PRINTER_STATUS_PAPER_OUT|PRINTER_STATUS_PAPER_JAM|PRINTER_STATUS_DOOR_OPEN|PRINTER_STATUS_USER_INTERVENTION)
                || info->Attributes & PRINTER_ATTRIBUTE_WORK_OFFLINE || !info->pPortName
                || wcsstr(info->pPortName,L"PORTPROMPT:") || wcsstr(info->pPortName,L"FILE:"))return false;
            if(j.name=="check")return true;
            if(cancelled==j.id || SDL_GetTicks()>=j.until || p+1>=j.data.size())return false;
            wchar_t title[]=L"Spool label",raw[]=L"RAW";
            DOC_INFO_1W doc={title,nullptr,raw};
            if(!StartDocPrinterW(h,1,(LPBYTE)&doc))return false;
            DWORD length=(DWORD)(j.data.size()-p-1),written=0;
            if(StartPagePrinter(h) && WritePrinter(h,(LPVOID)(j.data.data()+p+1),length,&written)
                && length==written && cancelled!=j.id && EndPagePrinter(h) && EndDocPrinter(h))return true;
            AbortPrinter(h);return false;
        }();
        ClosePrinter(h);
        return ok;
    }
#undef PROC
};

bool samplePhoto(const string &path){
    using namespace winrt::Windows::Storage;
    using namespace winrt::Windows::Graphics::Imaging;
    if(path.size()<11 || path.substr(path.size()-10)!="sample.bin")return false;
    auto full=winrt::to_hstring(path);
    wstring local=full.c_str();
    replace(local.begin(),local.end(),L'/',L'\\');
    auto source=StorageFile::GetFileFromPathAsync(local).get();
    auto file=source.OpenAsync(FileAccessMode::Read).get();
    auto decoder=BitmapDecoder::CreateAsync(file).get();
    auto w=decoder.PixelWidth(),h=decoder.PixelHeight();
    if(!w||!h||uint64_t(w)*h>80000000)return false;
    double k=min(1.,1440./max(w,h));
    BitmapTransform transform;
    transform.ScaledWidth(max(1u,unsigned(w*k)));
    transform.ScaledHeight(max(1u,unsigned(h*k)));
    auto bitmap=decoder.GetSoftwareBitmapAsync(BitmapPixelFormat::Bgra8,BitmapAlphaMode::Premultiplied,
        transform,ExifOrientationMode::RespectExifOrientation,ColorManagementMode::ColorManageToSRgb).get();
    auto next=source.GetParentAsync().get().CreateFileAsync(L"sample.bin.png",CreationCollisionOption::ReplaceExisting).get();
    auto stream=next.OpenAsync(FileAccessMode::ReadWrite).get();
    auto encoder=BitmapEncoder::CreateAsync(BitmapEncoder::PngEncoderId(),stream).get();
    encoder.SetSoftwareBitmap(bitmap);
    encoder.FlushAsync().get();
    stream.Close();
    return true;
}
bool handoff(const Job& j,string& result) {
    using namespace winrt::Windows::Security::Cryptography;
    using C=CryptographicBuffer;
    if(j.data.size()>2048)return false;
    string ps=R"PS(# Embedded into the Windows service with the public verification certificate.
# No user-supplied code, URLs, paths of targets or command text.
$ErrorActionPreference='Stop'
try {
    $values=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('@@DATA@@'))|ConvertFrom-Json
    $path=[IO.Path]::GetFullPath($values[0])
    if([IO.Path]::GetFileName($path) -cne 'upgrade.zip'){throw 'archive'}
    $meta=Get-Content -Raw -LiteralPath ([IO.Path]::ChangeExtension($path,'json')) |ConvertFrom-Json
    if($meta.Version -cne $values[1] -or $meta.Sha256 -cne $values[2] -or
        $meta.Version -notmatch '^\d+\.\d+\.\d+$' -or [version]$meta.Version -le [version]$values[3] -or
        $meta.Sha256 -cnotmatch '^[0-9a-f]{64}$' -or $meta.Size -lt 1 -or $meta.Size -gt 67108864){throw 'manifest'}
    $cert=[Security.Cryptography.X509Certificates.X509Certificate2]::new([Convert]::FromBase64String('MIIFCjCCAvKgAwIBAgIQaUJwLiIqU7VFLRrXXCYI/DANBgkqhkiG9w0BAQsFADAdMRswGQYDVQQDDBJFbW90aW9uQ2hpcE1pc3NpbmcwHhcNMjYxMjI2MDk0ODIwWhcNMzYxMjI2MDk1ODIwWjAdMRswGQYDVQQDDBJFbW90aW9uQ2hpcE1pc3NpbmcwggIiMA0GCSqGSIb3DQEBAQUAA4ICDwAwggIKAoICAQDHBxhy+bxnWxwLL0vkuGmhiV25pGcIupq8rYO0Sf/tkfI5drZaQff+z1BcolNMT950xw24U1g1M6Bcck7enX69W6X19K5Q+UQWqruhnZmTqPxeLQTJC/8kCprzUrL0PiIehk+gVkEvwvJK0NBGsskw7I6v3BlF7mNOdIxmjC9V7TpvYmuNgtXiZj/zUj+p1S8XKgoUcuUwmstaa+RaG6924PEB26x8ZV9iPVpQXqL4d/5ca1SbwNS2kKr47/iL8T35gByxMSEhMyGEi9VSQF+233yeOhhiCkqQeLxk+dS46MvEABAHjVH/gfp4Nfg/QUt2hfr53P9prkfx//g39t3uC2jrdhcL7bPCsGQRfJ2DUo6Z8W/qI8y54zJ9k1QYk0wkqH0TNfgoSfIUsSqSuoAjl2o+hI+eomuFzWGBmnzCQA6lAd9UtaIgojGISBYc6vhXcdoDXvnMrm7zRPWblM8/iidnf2Togic0U+rYx4Xeki5bqPPCh6idhAYw93IGVx4xqhq6x7WbSxlBSczJq0FP+xb9JEwXVr1LoXqZSlUb+2SrtO6AKw0K2sHgDZGNVvWH555V724y7W8zYUg3tbgJQ76bmTbAUC0Rz9MI9j0ZQxnlC7ILuwWtStIeDdYhwsTVBQIppURkRdGvv+iFttWJlpxH6B6YaznuDgaA9wrw/QIDAQABo0YwRDAOBgNVHQ8BAf8EBAMCB4AwEwYDVR0lBAwwCgYIKwYBBQUHAwMwHQYDVR0OBBYEFKxhdd2VhZY8ybKTH9NcjRDt9pieMA0GCSqGSIb3DQEBCwUAA4ICAQCPBjd+inc7utZG9JmQ+F76YQdRyEgd2/qGjVwq5u/hJ720MLyiPG1RM/VE7PuxItqorED+Sc8Bs9YO9uKw6o8eOKUX5UmoOsBXbIGtyVGeYOudQ3GefmvmWdkXmm8PL6KnNenHmE3c+t9KAorAXCaakO9/jli3A97RTPigyuCjEydV78PBSTfwBNVa9YEjRcXhxQV5J3IirUc4BMGKorPhAaVleLtkCHyjaaldC9f71Mo0laVHVZuA+2EgI1cVmp8bw7VrGawe2GEM+KIzN0VO3+KHr5yQLbWqwQM2g1S64tudDWKcWndOZWCtZWMmqpzaF8a1T6lQuRH1gq+cT/sStazexFg8sk8QDH+pJ9z7PEtNRlw6CfuPDOJBJwh1Q4o2p22GFPbbpwP8JLJlDa9SRKY56x3Ph5l/nKAQUIBg9U+SN3CnjhW16KffUAI8hgYavwcTtejJ7cKbEVspOI++QlOSBtyfnih7wgogBCa/zg3MZXBPTh9IbMwaWypsUeNmKodsJYs2ia0U06Us69zistpEWaQeP7tFimm7ZoIdGb5eWsfQqTqoqgRTDSW3Mn3MNmpGj4THCONpvbzoZ2bRQLgUWOKmvPFkupz5z+LWbdm8PfdsTHP3RistI+krAZ10o8bOJAfT9HmJvvsSp/oFqPx5mQZR7BCN522w/inkpA=='))
    $key=[Security.Cryptography.X509Certificates.RSACertificateExtensions]::GetRSAPublicKey($cert)
    $payload=[Text.Encoding]::ASCII.GetBytes((@('Spool/Windows/x64/1',$meta.Version,$meta.Size,$meta.Sha256,'') -join [char]10))
    if(!$key.VerifyData($payload,[Convert]::FromBase64String($meta.Signature),[Security.Cryptography.HashAlgorithmName]::SHA256,[Security.Cryptography.RSASignaturePadding]::Pkcs1)){throw 'signature'}
    $inputFile=[IO.File]::OpenRead($path)
    $digest=[Security.Cryptography.SHA256]::Create()
    try { $actual=[BitConverter]::ToString($digest.ComputeHash($inputFile)).Replace('-','') } finally { $digest.Dispose() }
    if($inputFile.Length -ne $meta.Size -or $actual -ne $meta.Sha256){throw 'checksum'}
    if('@@ACTION@@' -ne 'install'){exit 0}
    $app=Get-Process -Id @@PARENT@@
    if($app.ProcessName -notin 'Spool','next'){throw 'unexpected application'}
    $entry=if($app.ProcessName -eq 'Spool'){'Spool.exe'}else{'next.exe'}
    $root=[IO.Path]::GetDirectoryName($app.Path)
    $staging=New-Item -ItemType Directory -Path (Join-Path $root ('.upgrade-'+[Guid]::NewGuid().ToString('N')))
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Compression.ZipFile]::ExtractToDirectory($path,$staging.FullName)
    $inputFile.Dispose()
    # Keep the launcher's existing path for shortcuts and the 1.x migration helper.
    # Each signed archive must contain exactly one permitted application executable.
    $binary=@(Get-ChildItem -LiteralPath $staging.FullName -Filter '*.exe' -File -Force)
    if($binary.Count -ne 1 -or $binary[0].Name -notin 'Spool.exe','next.exe'){throw 'unexpected executable'}
    if($binary[0].Name -ne $entry){Rename-Item -LiteralPath $binary[0].FullName -NewName $entry}
    foreach($part in 'app.boot','petite.boot','SDL3.dll','content',$entry){
        if(!(Test-Path -LiteralPath (Join-Path $staging.FullName $part))){throw 'missing runtime'}
    }
    $parts=Get-ChildItem -LiteralPath $staging.FullName -Force
    foreach($part in $parts){
        if($part.Name -notmatch '^(content|Spool\.exe|next\.exe|[\w.-]+\.dll|app\.boot|petite\.boot|NOTICES\.txt)$'){throw 'unknown runtime file'}
    }
    $backup=New-Item -ItemType Directory -Path (Join-Path $root ('.previous-'+[Guid]::NewGuid().ToString('N')))
    $event=[Threading.EventWaitHandle]::OpenExisting('@@EVENT@@')
    $null=$event.Set()
    if(!$app.WaitForExit(90000)){throw 'still active'}
    $old=@()
    $new=@()
    try {
        foreach($part in $parts){
            $dest=Join-Path $root $part.Name
            if([IO.Path]::GetDirectoryName($dest) -ne $root){throw 'invalid target'}
            if(Test-Path -LiteralPath $dest){
                $item=Get-Item -LiteralPath $dest -Force
                if($item.Attributes -band [IO.FileAttributes]::ReparsePoint){throw 'link'}
                Move-Item -LiteralPath $item.FullName -Destination $backup.FullName
                $old+=$part.Name
            }
            Move-Item -LiteralPath $part.FullName -Destination $root
            $new+=$part.Name
        }
        Start-Process -FilePath (Join-Path $root $entry) -WorkingDirectory $root -WindowStyle Hidden
    } catch {
        foreach($file in $new){Move-Item -LiteralPath (Join-Path $root $file) -Destination $staging.FullName}
        foreach($file in $old){Move-Item -LiteralPath (Join-Path $backup.FullName $file) -Destination $root}
        throw
    }
} catch {exit (10+$_.InvocationInfo.ScriptLineNumber)}
exit 0
)PS";
    auto sub=[&](string key,string value){ps.replace(ps.find(key),key.size(),value);};
    string id=to_string(GetCurrentProcessId()),eventName="Local\\SpoolInstall"+id+"_"+to_string(j.id);
    sub("@@PARENT@@",id);sub("@@EVENT@@",eventName);sub("@@ACTION@@",j.name);
    sub("@@DATA@@",winrt::to_string(C::EncodeToBase64String(C::ConvertStringToBinary(winrt::to_hstring(j.data),BinaryStringEncoding::Utf8))));
    wchar_t sys[MAX_PATH];
    if(!GetSystemDirectoryW(sys,MAX_PATH))return false;
    wstring exe=wstring(sys)+L"\\WindowsPowerShell\\v1.0\\powershell.exe";
    wstring cmd=L"\""+exe+L"\" -NoProfile -NonInteractive -EncodedCommand "+C::EncodeToBase64String(C::ConvertStringToBinary(winrt::to_hstring(ps),BinaryStringEncoding::Utf16LE)).c_str();
    if(cmd.size()>32765)return false;
    STARTUPINFOW si{};si.cb=sizeof(si); PROCESS_INFORMATION pi{};
    HANDLE ready=CreateEventW(nullptr,TRUE,FALSE,winrt::to_hstring(eventName).c_str());
    if(!ready)return false;
    bool ok=false;
    DWORD failure=0;
    if(CreateProcessW(exe.c_str(),cmd.data(),nullptr,nullptr,FALSE,CREATE_NO_WINDOW,nullptr,sys,&si,&pi)){
        HANDLE handles[]={pi.hProcess,ready};
        auto wait=WaitForMultipleObjects(2,handles,FALSE,45000);
        DWORD exitCode=1; GetExitCodeProcess(pi.hProcess,&exitCode);
        ok=j.name=="verify" ? wait==WAIT_OBJECT_0 && !exitCode : wait==WAIT_OBJECT_0+1;
        failure=exitCode;
        CloseHandle(pi.hProcess);CloseHandle(pi.hThread);
    } else failure=GetLastError();
    CloseHandle(ready);
    result=ok?(j.name=="verify"?"ready":"restart"):to_string(failure);
    return ok;
}

struct Host {
    mutex lock;
    condition_variable changed;
    deque<Job> jobs;
    atomic<Sint64> cancelled{0};
    bool quitting=false;
    thread worker;
    Host():worker([this]{run();}){}
    void run(){
        winrt::init_apartment();
        Driver printer;
        while(true){
            Job j;
            { unique_lock<mutex> g(lock); changed.wait(g,[&]{return quitting||!jobs.empty();});
              if(quitting)break;
              j=move(jobs.front()); jobs.pop_front(); }
            string text;
            bool ok=false;
            try {
                if(j.id==cancelled || SDL_GetTicks()>=j.until)continue;
                if(j.name=="tcp9100"){
                    WSADATA wsa{};
                    if(!WSAStartup(MAKEWORD(2,2),&wsa)){
                        ok=streamJob(j.data.data(),(int)j.data.size(),j.until,
                            [](void *p,Sint64 id){return static_cast<Host*>(p)->cancelled.load()==id;},this,j.id);
                        WSACleanup();
                    }
                }
                if(j.name=="sample")ok=samplePhoto(j.data);
                if(j.name=="queues")ok=printer.listRows(text);
                if(j.name=="raw"||j.name=="check")ok=printer.queue(j,cancelled);
                if(j.name=="cost"){
                    using namespace winrt::Windows::Networking::Connectivity;
                    auto profile=NetworkInformation::GetInternetConnectionProfile();
                    auto cost=profile?profile.GetConnectionCost():ConnectionCost(nullptr);
                    text=cost&&cost.NetworkCostType()==NetworkCostType::Unrestricted && !cost.Roaming() && !cost.OverDataLimit()?"free":"metered";
                    ok=true;
                }
                if(j.name=="verify"||j.name=="install")ok=handoff(j,text);
            } catch(...){ok=false;}
            moi_service_reply(j.id,ok,text.data(),(int)text.size());
        }
        winrt::uninit_apartment();
    }
};
void* attach(Sint64 id){channel_id=id;return new Host;}
void invoke(void *p,Sint64 id,const char *name,const void *bytes,int n,int timeout){
    auto h=(Host*)p;lock_guard<mutex> g(h->lock);
    h->jobs.push_back({id,name,n?string((const char*)bytes,n):string(),SDL_GetTicks()+timeout});h->changed.notify_one();
}
void cancelHost(void *p,Sint64 id){((Host*)p)->cancelled=id;}
void detach(void *p){
    channel_id=0;auto h=(Host*)p;
    {lock_guard<mutex> g(h->lock);h->quitting=true;h->changed.notify_one();}
    h->worker.join();delete h;
}
}
extern "C" const MoiPluginV2 moi_spool_host_plugin = {initKeys,nullptr,shortcut};
extern "C" const MoiDesktopService moi_service_spool_host={attach,nullptr,invoke,cancelHost,nullptr,detach};
