#pragma once
#include "lsposed_abi.h"
#include "duration_policy.h"
#include <atomic>

namespace hdls {
// No mutex/worker is constructed in the shared spawner, and no blocking lock is held across OEM code.
// Only the admitted helper instance layout may be passed to the actual replacement.
class DurationDetour {
public:
    using Update = void (*)(void*);
    enum class State { Fresh, Installed, Refused };
    using Observer = void (*)(unsigned calls, unsigned writes);
    bool install(const NativeApi& api, void* target, unsigned permille, Observer observer=nullptr);
    static void replacement(void* self);
    State state() const { return state_; }
    unsigned calls() const { return calls_.load(); }
    unsigned writes() const { return writes_.load(); }
    // One independent detour per process. The backend fills this continuation before publishing its patch.
    static DurationDetour instance;
private:
    State state_=State::Fresh;
    Update original_=nullptr;
    unsigned permille_=1000;
    Observer observer_=nullptr;
    std::atomic_flag serial_=ATOMIC_FLAG_INIT;
    std::atomic<unsigned> calls_{0}, writes_{0};
};
}
