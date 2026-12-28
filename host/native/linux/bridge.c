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
static void *attachKeys(Sint64 id){ channel_id=id; return &channel_id; }
#include <dlfcn.h>
#include <string.h>
static SDL_Thread *decoder;
typedef struct { Sint64 id; char *path; } Sample;
static int sampleImage(void *payload){
    Sample *job=payload;
    static void *lib;
    if(!lib)lib=dlopen("libgdk_pixbuf-2.0.so.0",RTLD_NOW|RTLD_LOCAL);
    bool ok=false;
    if(lib){
        void *(*info)(const char*,int*,int*)=dlsym(lib,"gdk_pixbuf_get_file_info");
        void *(*load)(const char*,int,int,int,void*)=dlsym(lib,"gdk_pixbuf_new_from_file_at_scale");
        void *(*orient)(void*)=dlsym(lib,"gdk_pixbuf_apply_embedded_orientation");
        int (*save)(void*,const char*,const char*,void*,...)=dlsym(lib,"gdk_pixbuf_save");
        void (*release)(void*)=dlsym(lib,"g_object_unref");
        int w=0,h=0;
        if(info && load && orient && save && release && info(job->path,&w,&h)
           && w>0 && h>0 && (Sint64)w*h<=80000000) {
            void *src=load(job->path,1440,1440,1,NULL);
            if(src){
                void *image=orient(src);
                if(image) {
                    char *out=NULL;
                    SDL_asprintf(&out,"%s.png",job->path);
                    if(out)ok=save(image,out,"png",NULL,NULL)!=0;
                    SDL_free(out);release(image);
                }
                release(src);
            }
        }
        /* GObject types stay registered until process exit. */
    }
    moi_service_reply(job->id,ok,NULL,0);
    SDL_free(job->path);SDL_free(job);
    return 0;
}
static SDL_Thread *sender;
typedef struct { Sint64 id; int n; Uint64 until; char bytes[]; } Delivery;
static SDL_AtomicInt sending,stopping;
static Sint64 deliveryId;
static bool stoppedDelivery(void *owner,Sint64 id) {
    (void)owner;(void)id;
    return SDL_GetAtomicInt(&stopping)!=0;
}
static void cancelDelivery(void *p,Sint64 id){
    (void)p;
    if(deliveryId==id)SDL_SetAtomicInt(&stopping,1);
}
static int deliver(void *payload){
    Delivery *j=payload;
    bool ok=streamJob(j->bytes,j->n,j->until,stoppedDelivery,NULL,j->id);
    SDL_SetAtomicInt(&sending,0);
    moi_service_reply(j->id,ok,NULL,0);
    SDL_free(j);
    return 0;
}
static void closeKeys(void *p){
    (void)p; channel_id=0;
    SDL_SetAtomicInt(&stopping,1);
    if(sender)SDL_WaitThread(sender,NULL);
    sender=NULL;
    if(decoder)SDL_WaitThread(decoder,NULL);
    decoder=NULL;
}
static void invoke(void *p,Sint64 id,const char *name,const void *data,int n,int timeout) {
    (void)p;
    if(strcmp(name,"tcp9100")==0 && n>=4 && n<=65536 && !SDL_GetAtomicInt(&sending)){
        if(sender)SDL_WaitThread(sender,NULL);
        sender=NULL;
        Delivery *j=SDL_malloc(sizeof *j+n);
        if(j){
            j->id=id;j->n=n;j->until=SDL_GetTicks()+timeout;
            SDL_memcpy(j->bytes,data,n);
            deliveryId=id;
            SDL_SetAtomicInt(&stopping,0);
            SDL_SetAtomicInt(&sending,1);
            sender=SDL_CreateThread(deliver,"tcp9100",j);
            if(sender)return;
            SDL_SetAtomicInt(&sending,0);
            SDL_free(j);
        }
    }
    if(strcmp(name,"sample")==0 && n>11 && !memcmp((const char*)data+n-11,"/sample.bin",11)) {
        if(decoder)SDL_WaitThread(decoder,NULL);
        Sample *job=SDL_malloc(sizeof *job);
        if(job){
            job->id=id;job->path=SDL_strndup(data,n);
            decoder=job->path?SDL_CreateThread(sampleImage,"sample",job):NULL;
            if(decoder)return;
            SDL_free(job->path);SDL_free(job);
        }
    }
    moi_service_reply(id,false,NULL,0);
}
const MoiPluginV2 moi_spool_host_plugin = {.init=initKeys,.event=shortcut};
const MoiDesktopService moi_service_spool_host={attachKeys,NULL,invoke,cancelDelivery,NULL,closeKeys};
