// Compile only with the test copy of launcher.cpp.in produced by windows-launch.ps1.
#include <windows.h>
#include <shlobj.h>
#include <thread>
#include <fstream>
#include <winrt/base.h>
using SDL_Window=int;
void initKeys(int*){}
void SDL_ShowWindow(int*){}
void SDL_HideWindow(int*){}
HRESULT testFolder(void*,int id,void*,DWORD,wchar_t* dir){
    return GetFullPathNameW(id==CSIDL_PROGRAMS?L"Programs":L"Desktop",MAX_PATH,dir,nullptr)?S_OK:E_FAIL;
}
#include "isolated-launcher.h"
int wmain(int argc,wchar_t**argv){
    spool_start::init(nullptr);
    if(argc!=2 || wcscmp(argv[1],L"test project.spool"))return 11;
    bool old=spool_start::same(std::filesystem::path(argv[0]).filename(),L"next.exe");
    if(!old && std::filesystem::exists("broken"))return 9;
    std::ofstream("result")<<(old?"fallback":"canonical");
    return 0;
}