#include "lsposed_abi.h"
#include "lab_policy.h"
#include "duration_detour.h"
#include "sha256.h"
#include <android/log.h>
#include <link.h>
#include <unistd.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <atomic>
#include <cstring>
#ifndef HD_BUILD
#define HD_BUILD "00000000"
#endif
#define REPORT(fmt, ...) __android_log_print(ANDROID_LOG_INFO,"HyperDreamLsNative", "build=" HD_BUILD " pid=%d " fmt,getpid(),##__VA_ARGS__)
namespace {
hdls::NativeApi backend{};
std::atomic<bool> finished{false};
std::atomic_flag scanning=ATOMIC_FLAG_INIT;
bool child_launcher() {
    char name[128]{};int fd=open("/proc/self/cmdline",O_RDONLY|O_CLOEXEC);
    if(fd<0)return false;
    const ssize_t n=read(fd,name,sizeof(name));close(fd);
    struct stat st{};
    return n>0 && lstat("/data/user/0/com.miui.home",&st)==0 && S_ISDIR(st.st_mode)
        && hdls::launcher(name,size_t(n),unsigned(getuid()),unsigned(st.st_uid));
}
hdls::Config read_config() {
    // openat + O_NOFOLLOW excludes a substituted final directory or file.
    int dir=open(hdls::kDirectory,O_RDONLY|O_DIRECTORY|O_CLOEXEC|O_NOFOLLOW);
    if(dir<0)return {};
    struct stat st{};
    if(fstat(dir,&st)!=0 || st.st_uid!=0 || (st.st_mode&022)!=0){close(dir);return {};}
    int fd=openat(dir,"duration.conf",O_RDONLY|O_CLOEXEC|O_NOFOLLOW);close(dir);
    if(fd<0)return {};
    char bytes[33]{};hdls::Config result;
    if(fstat(fd,&st)==0 && S_ISREG(st.st_mode) && st.st_uid==0 && st.st_nlink==1 && (st.st_mode&022)==0 && st.st_size>0 && st.st_size<=32) {
        const ssize_t n=read(fd,bytes,sizeof(bytes));if(n==st.st_size)result=hdls::parse(bytes,size_t(n),HD_BUILD);
    }
    close(fd);return result;
}
void observed(unsigned calls,unsigned writes) {
    REPORT("stage=DURATION_CALL_OBSERVED calls=%u writes=%u visual_verified=0",calls,writes);
}
int image(dl_phdr_info* info,size_t,void* opaque) {
    if(!hdls::target_image(info->dlpi_name))return 0;
    if(finished.exchange(true,std::memory_order_acq_rel))return 1;
    const auto config=*static_cast<const hdls::Config*>(opaque);
    const ElfW(Phdr)* ro=nullptr;const ElfW(Phdr)* rx=nullptr;
    for(ElfW(Half) i=0;i<info->dlpi_phnum;i++) {
        const auto& p=info->dlpi_phdr[i];
        if(p.p_type!=PT_LOAD)continue;
        if(p.p_vaddr==hyperdream::kReadOnlyRva && p.p_filesz==hyperdream::kReadOnlySize && p.p_memsz==p.p_filesz && p.p_flags==PF_R)ro=&p;
        if(p.p_vaddr==hyperdream::kExecRva && p.p_filesz==hyperdream::kExecSize && p.p_memsz==p.p_filesz && p.p_flags==(PF_R|PF_X))rx=&p;
    }
    if(!ro||!rx){REPORT("stage=PROFILE_REJECTED reason=SEGMENTS");return 1;}
    const auto* base=reinterpret_cast<const unsigned char*>(info->dlpi_addr);
    if(!hyperdream::matches_sha256(base+ro->p_vaddr,ro->p_filesz,hyperdream::kReadOnlyHash)
        || !hyperdream::matches_sha256(base+rx->p_vaddr,rx->p_filesz,hyperdream::kExecHash)) {
        REPORT("stage=PROFILE_REJECTED reason=IMMUTABLE_HASHES");return 1;
    }
    auto* target=const_cast<unsigned char*>(base)+hyperdream::kDurationUpdater;
    if(std::memcmp(target,hyperdream::kUpdaterPrologue,sizeof(hyperdream::kUpdaterPrologue))) {
        REPORT("stage=PROFILE_REJECTED reason=PROLOGUE");return 1;
    }
    REPORT("stage=PROFILE_MATCH mode=%u visual_verified=0",config.mode);
    if(config.mode!=2 || config.permille==1000) {REPORT("stage=READ_ONLY_NO_DETOUR");return 1;}
    const bool installed=hdls::DurationDetour::instance.install(backend,target,config.permille,observed);
    REPORT("stage=%s scale=%u visual_verified=0",installed?"DURATION_HOOK_INSTALLED":"DURATION_HOOK_REFUSED",config.permille);
    return 1;
}
void loaded(const char*,void*) {
    // Called by LSPosed, not by our own dlopen/setprogname/property hooks.
    // Never create a thread, install a detour, or latch an attempted flag in the spawner.
    if(!child_launcher())return;
    if(finished.load(std::memory_order_acquire) || scanning.test_and_set(std::memory_order_acquire))return;
    auto config=read_config();
    if(config.mode!=0)dl_iterate_phdr(image,&config);
    scanning.clear(std::memory_order_release);
}
}
extern "C" __attribute__((visibility("default"))) __attribute__((used))
hdls::Loaded native_init(const hdls::NativeApi* api) {
    if(!hdls::supported(api))return nullptr;
    backend=*api;
    // Deliberately no native work at initialization: may execute before fork.
    return loaded;
}
