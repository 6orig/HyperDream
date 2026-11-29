#include "duration_detour.h"
#include <cmath>
#include <cstring>
namespace hdls {
DurationDetour DurationDetour::instance;
namespace { thread_local unsigned depth=0; }
bool DurationDetour::install(const NativeApi& api, void* target, unsigned p, Observer observer) {
    if(state_!=State::Fresh)return false;
    state_=State::Refused;
    if(!supported(&api) || !target || (p!=750 && p!=1500))return false;
    permille_=p;
    observer_=observer;
    const int result=api.hook(target,reinterpret_cast<void*>(replacement),reinterpret_cast<void**>(&original_));
    if(result!=0 || !original_) {
        // A backend that says success without a continuation is not considered installed.
        // Best-effort undo is not a guarantee that an already broken backend is safe.
        if(result==0)api.unhook(target);
        return false;
    }
    state_=State::Installed;
    return true;
}
void DurationDetour::replacement(void* self) {
    auto& detour=instance;
    Update original=detour.original_;
    if(!original)return; // Never dereference a missing continuation from a broken backend.
    const bool outer=depth++==0;
    const bool owner=outer && !detour.serial_.test_and_set(std::memory_order_acquire);
    original(self); // Original once even for null arguments, recursion, or concurrent entry.
    --depth;
    detour.calls_.fetch_add(1,std::memory_order_relaxed);
    if(!owner)return;
    if(self) {
        auto* field=reinterpret_cast<uint32_t*>(static_cast<unsigned char*>(self)+hyperdream::kRatioField);
        if(reinterpret_cast<uintptr_t>(field)%alignof(uint32_t)==0) {
            uint32_t before=__atomic_load_n(field,__ATOMIC_RELAXED);float raw;
            std::memcpy(&raw,&before,4);
            const hyperdream::DurationConfig c{hyperdream::kConfigMagic,1,detour.permille_};
            const float adjusted=hyperdream::scaled_ratio(raw,c);
            uint32_t after;std::memcpy(&after,&adjusted,4);
            if(before!=after && __atomic_compare_exchange_n(field,&before,after,false,__ATOMIC_RELAXED,__ATOMIC_RELAXED))
                detour.writes_.fetch_add(1,std::memory_order_relaxed);
        }
    }
    detour.serial_.clear(std::memory_order_release);
    const unsigned calls=detour.calls_.load(std::memory_order_relaxed);
    if(calls<=8 && detour.observer_)detour.observer_(calls,detour.writes_.load(std::memory_order_relaxed));
}
}
