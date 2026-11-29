#include "lsposed_abi.h"
#include "lab_policy.h"
#include "duration_detour.h"
#include <cassert>
#include <cmath>
#include <atomic>
#include <cstring>
#include <thread>
#include <string>
#include <limits>
using namespace hdls;
extern "C" hdls::Loaded native_init(const hdls::NativeApi*);
namespace {
struct alignas(8) Helper { unsigned char prefix[16]{}; float ratio=0; };
std::atomic<unsigned> originals{0};
unsigned installs=0,unhooks=0;
int backend_result=0;
bool missing=false,recursive=false,concurrent=false;
std::atomic<unsigned> entering{0};
thread_local bool recursing=false;
float raw=1;
void original(void* ptr) {
    ++originals;
    if(concurrent) {++entering;while(entering.load()<2)std::this_thread::yield();}
    if(recursive && !recursing) {recursing=true;DurationDetour::replacement(ptr);recursing=false;}
    if(ptr)std::memcpy(static_cast<char*>(ptr)+16,&raw,4);
}
int hook(void*,void* replacement,void** backup) {
    ++installs;assert(replacement==reinterpret_cast<void*>(DurationDetour::replacement));
    if(!missing)*backup=reinterpret_cast<void*>(original);
    return backend_result;
}
int unhook(void*) {++unhooks;return 0;}
NativeApi api{2,hook,unhook};
void* target=reinterpret_cast<void*>(uintptr_t(0x1000));
}
int main(int argc,char** argv) {
    assert(argc==2);const std::string mode=argv[1];
    if(mode=="entry") {
        assert(native_init(nullptr)==nullptr);
        NativeApi unsupported{3,hook,unhook};assert(native_init(&unsupported)==nullptr);
        NativeApi incomplete{2,hook,nullptr};assert(native_init(&incomplete)==nullptr);
        auto loaded=native_init(&api);assert(loaded);assert(installs==0);
        // The actual entry/callback cannot be tricked into hooking a host/non-launcher by a library name.
        loaded("libapp_launcher.so",nullptr);loaded(nullptr,nullptr);assert(installs==0);
        assert(DurationDetour::instance.state()==DurationDetour::State::Fresh);return 0;
    }
    if(mode=="policy") {
        assert(supported(&api));assert(!supported(nullptr));NativeApi invalid{3,hook,unhook};assert(!supported(&invalid));
        assert(!launcher("com.miui.home",13,10042,10042));
        assert(launcher("com.miui.home",14,10042,10042));
        assert(!launcher("com.miui.home:other",19,10042,10042));
        assert(!launcher("hyos_spawner",13,10042,10042));
        assert(!launcher("com.miui.home",14,0,0));assert(!launcher("com.miui.home",14,110042,110042));
        assert(!launcher("com.miui.home",14,10042,10043));
        assert(target_image("/data/app/pkg/base.apk!/lib/arm64-v8a/libapp_launcher.so"));
        assert(!target_image("libapp_launcher.so.other"));assert(!target_image(nullptr));
        for(unsigned p:{750u,1000u,1500u})for(unsigned m:{0u,1u,2u}) {
            const std::string text="HDL2\n"+std::to_string(m)+"\n"+std::to_string(p)+"\n1234abcd\n";
            auto config=parse(text.data(),text.size(),"1234abcd");assert(config.mode==m && config.permille==p);
        }
        for(const char* bad:{"", "HDL1\n3\n1500\n", "HDL1\n2\n10000\n", "HDL1\n2\n0750\n", "HDL1\n2\n750", "HDL1\n2\n750\ntrailing"}) {
            const auto c=parse(bad,std::strlen(bad),"1234abcd");assert(c.mode==0 && c.permille==1000);
        }
        for(const char* bad:{"HDL2\n3\n1500\n1234abcd\n","HDL2\n2\n0750\n1234abcd\n","HDL2\n2\n9999\n1234abcd\n","HDL2\n2\n1500\nabcdef12\n"})
            assert(parse(bad,std::strlen(bad),"1234abcd").mode==0);
        const char* good="HDL2\n2\n1500\n1234abcd\n";
        for(size_t length=0;length<std::strlen(good);length++)assert(parse(good,length,"1234abcd").mode==0);
        assert(parse(good,std::strlen(good),nullptr).mode==0);
        assert(parse(good,std::strlen(good),"1234ABCd").mode==0);
        assert(parse(nullptr,0,"1234abcd").mode==0);return 0;
    }
    auto& d=DurationDetour::instance;
    if(mode=="backend_failure") {backend_result=-1;assert(!d.install(api,target,1500));assert(installs==1);assert(d.state()==DurationDetour::State::Refused);assert(!d.install(api,target,1500));return 0;}
    if(mode=="no_continuation") {missing=true;assert(!d.install(api,target,1500));assert(unhooks==1);return 0;}
    if(mode=="unit_scale") {assert(!d.install(api,target,1000));assert(installs==0);return 0;}
    if(mode=="null_backend") {NativeApi no{2,nullptr,unhook};assert(!d.install(no,target,1500));assert(installs==0);return 0;}
    if(mode=="null_target") {assert(!d.install(api,nullptr,1500));assert(installs==0);return 0;}
    const unsigned p=mode=="scale075"?750:1500;
    assert(d.install(api,target,p));assert(d.state()==DurationDetour::State::Installed);assert(!d.install(api,target,p));assert(installs==1);
    Helper h;
    if(mode=="concurrent") {
        concurrent=true;Helper other;
        std::thread a([&]{DurationDetour::replacement(&h);});
        std::thread b([&]{DurationDetour::replacement(&other);});a.join();b.join();
        assert(originals==2);assert(d.writes()==1);
        assert((h.ratio==1.5f && other.ratio==1.f)||(h.ratio==1.f && other.ratio==1.5f));return 0;
    }
    if(mode=="recursion") {
        recursive=true;DurationDetour::replacement(&h);assert(originals==2);assert(h.ratio==1.5f);assert(d.writes()==1);return 0;
    }
    for(float value:{0.f,.5f,1.f,1.5f,4.f,-1.f,5.f,std::numeric_limits<float>::infinity(),std::numeric_limits<float>::quiet_NaN()}) {
        raw=value;const unsigned before=originals.load();DurationDetour::replacement(&h);assert(originals==before+1);
        const float expected=std::isfinite(value)&&value>=0&&value<=4?value*(float(p)/1000.f):value;
        assert((std::isnan(expected)&&std::isnan(h.ratio))||h.ratio==expected);
    }
    DurationDetour::replacement(nullptr);assert(originals==10);
    raw=1;char unaligned[32]{};DurationDetour::replacement(unaligned+1);float result;std::memcpy(&result,unaligned+17,4);assert(result==1);
    return 0;
}
