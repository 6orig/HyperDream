#include "native_duration.h"
#include "duration_policy.h"
#include "sha256.h"
#include <android/log.h>
#include <atomic>
#include <mutex>
#include <fcntl.h>
#include <unistd.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <cerrno>
#ifndef HD_BUILD
#define HD_BUILD "local"
#endif
namespace {
#define REPORT(fmt, ...) __android_log_print(ANDROID_LOG_INFO,"HyperDreamNative", \
    "build=" HD_BUILD " pid=%d " fmt,getpid(),##__VA_ARGS__)
const Api* backend=nullptr;
hyperdream::DurationConfig config;
using Update=void (*)(void*);
Update original_update=nullptr;
std::atomic<bool> attempted{false};
std::atomic<unsigned> observations{0};
std::mutex update_mutex;
void update(void* self) {
    std::lock_guard<std::mutex> serial(update_mutex);
    original_update(self); // Exact analysed native ABI: x0=self; no result consumed by callers.
    if(!self) return;
    auto* field=reinterpret_cast<uint32_t*>(static_cast<unsigned char*>(self)+hyperdream::kRatioField);
    uint32_t before=__atomic_load_n(field,__ATOMIC_RELAXED); float raw;std::memcpy(&raw,&before,4);
    const float adjusted=hyperdream::scaled_ratio(raw,config);
    if(!std::isfinite(raw) || raw<0 || raw>4) {
        if(observations.fetch_add(1)<8) { REPORT("stage=DURATION_VALUE_REJECTED visual_verified=0"); }
        return;
    }
    uint32_t after;std::memcpy(&after,&adjusted,4);
    // Do not overwrite an intervening update from another thread.
    const bool written=before!=after && __atomic_compare_exchange_n(field,&before,after,false,__ATOMIC_RELAXED,__ATOMIC_RELAXED);
    if(observations.fetch_add(1)<8)REPORT("stage=%s original=%.4f result=%.4f scale=%u visual_verified=0",
        written?"DURATION_RATIO_APPLIED":"DURATION_UPDATE_OBSERVED",double(raw),double(written?adjusted:raw),config.permille);
}
}
void ConfigureNativeDuration(const Api* api,void* handle) {
    backend=api;
    if(!api || !api->connectCompanion) {REPORT("stage=DURATION_CONFIG_UNAVAILABLE");return;}
    int fd=api->connectCompanion(handle);
    if(fd<0) {REPORT("stage=DURATION_CONFIG_UNAVAILABLE");return;}
    timeval timeout{1,0};
    if(setsockopt(fd,SOL_SOCKET,SO_RCVTIMEO,&timeout,sizeof(timeout))!=0) {close(fd);REPORT("stage=DURATION_CONFIG_UNAVAILABLE");return;}
    hyperdream::DurationConfig received;size_t used=0;
    while(used<sizeof(received)) {
        ssize_t n=recv(fd,reinterpret_cast<char*>(&received)+used,sizeof(received)-used,0);
        if(n<0 && errno==EINTR)continue;
        if(n<=0)break;
        used+=size_t(n);
    }
    close(fd);
    if(used!=sizeof(received) || !hyperdream::valid_config(received)) {REPORT("stage=DURATION_CONFIG_REJECTED");return;}
    config=received;
    REPORT("stage=DURATION_CONFIG enabled=%u scale=%u",config.enabled,config.permille);
}
void TryNativeDuration(dl_phdr_info* image) {
    if(attempted.exchange(true))return;
    if(!config.enabled || config.permille==1000) {REPORT("stage=DURATION_DISABLED");return;}
    const ElfW(Phdr)* ro=nullptr;const ElfW(Phdr)* rx=nullptr;
    for(ElfW(Half) i=0;i<image->dlpi_phnum;i++) {
        const auto& p=image->dlpi_phdr[i];
        if(p.p_type!=PT_LOAD)continue;
        if(p.p_vaddr==hyperdream::kReadOnlyRva && p.p_filesz==hyperdream::kReadOnlySize && p.p_memsz==p.p_filesz && p.p_flags==PF_R)ro=&p;
        if(p.p_vaddr==hyperdream::kExecRva && p.p_filesz==hyperdream::kExecSize && p.p_memsz==p.p_filesz && p.p_flags==(PF_R|PF_X))rx=&p;
    }
    if(!ro || !rx) {REPORT("stage=DURATION_PROFILE_MISMATCH reason=SEGMENTS");return;}
    auto* base=reinterpret_cast<const unsigned char*>(image->dlpi_addr);
    if(!hyperdream::matches_sha256(base+ro->p_vaddr,ro->p_filesz,hyperdream::kReadOnlyHash)
        || !hyperdream::matches_sha256(base+rx->p_vaddr,rx->p_filesz,hyperdream::kExecHash)) {
        REPORT("stage=DURATION_PROFILE_MISMATCH reason=IMMUTABLE_HASHES");return;
    }
    auto* target=const_cast<unsigned char*>(base)+hyperdream::kDurationUpdater;
    if(std::memcmp(target,hyperdream::kUpdaterPrologue,sizeof(hyperdream::kUpdaterPrologue))) {
        REPORT("stage=DURATION_PROFILE_MISMATCH reason=PROLOGUE");return;
    }
    if(!backend || !backend->inlineHook) {REPORT("stage=DURATION_BACKEND_UNAVAILABLE");return;}
    const int result=backend->inlineHook(target,reinterpret_cast<void*>(update),reinterpret_cast<void**>(&original_update));
    REPORT("stage=%s result=%d profile=rust-df847e90 scale=%u visual_verified=0",
        result==0 && original_update?"DURATION_HOOK_INSTALLED":"DURATION_HOOK_FAILED",result,config.permille);
}
void NativeDurationCompanion(int fd) {
    hyperdream::DurationConfig selected;
    int input=open("/data/adb/modules/hyperdream_runtime/duration.conf",O_RDONLY|O_CLOEXEC|O_NOFOLLOW);
    if(input>=0) {
        struct stat st{};char bytes[33]{};
        if(fstat(input,&st)==0 && S_ISREG(st.st_mode) && st.st_uid==0 && (st.st_mode&077)==0 && st.st_size>0 && st.st_size<=32) {
            ssize_t n=read(input,bytes,sizeof(bytes)-1);
            if(n==st.st_size)selected=hyperdream::parse_config(bytes,size_t(n));
        }
        close(input);
    }
    size_t sent=0;
    while(sent<sizeof(selected)) {
        ssize_t n=send(fd,reinterpret_cast<const char*>(&selected)+sent,sizeof(selected)-sent,MSG_NOSIGNAL);
        if(n<0 && errno==EINTR)continue;
        if(n<=0)break;
        sent+=size_t(n);
    }
    close(fd);
}
