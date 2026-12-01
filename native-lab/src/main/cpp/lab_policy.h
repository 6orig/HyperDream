#pragma once
#include <cstring>
#include <cstdint>
#include <cstddef>
namespace hdls {
constexpr const char* kDirectory = "/data/user/0/com.miui.home/files/hyperdream-native-lab";
constexpr const char* kConfig = "/data/user/0/com.miui.home/files/hyperdream-native-lab/duration.conf";
struct Config { unsigned mode=0, permille=1000; }; // 0=off, 1=read-only probe, 2=explicit detour
inline bool scale(unsigned n) { return n==750 || n==1000 || n==1500; }
inline Config parse(const char* text, size_t n, const char* build) {
    if(!text || !build || std::strlen(build)!=8 || n<20 || n>21 || std::memcmp(text,"HDL2\n",5) || text[5]<'0' || text[5]>'2' || text[6]!='\n' || text[n-1]!='\n')return {};
    for(unsigned i=0;i<8;i++)if(!((build[i]>='0' && build[i]<='9') || (build[i]>='a' && build[i]<='f')))return {};
    if(std::memcmp(text+n-9,build,8) || text[n-10]!='\n' || text[7]=='0')return {};
    unsigned p=0;
    for(size_t i=7;i<n-10;i++) { if(text[i]<'0' || text[i]>'9')return {}; p=p*10+unsigned(text[i]-'0'); }
    return scale(p) ? Config{unsigned(text[5]-'0'),p} : Config{};
}
inline bool launcher(const char* cmdline, size_t count, unsigned uid, unsigned owner) {
    constexpr char target[]="com.miui.home";
    return uid>0 && uid<100000 && uid==owner && cmdline && count>=sizeof(target)
        && std::memcmp(cmdline,target,sizeof(target))==0;
}
inline bool target_image(const char* path) {
    if(!path)return false;
    const char* slash=std::strrchr(path,'/');
    return std::strcmp(slash?slash+1:path,"libapp_launcher.so")==0;
}
}
