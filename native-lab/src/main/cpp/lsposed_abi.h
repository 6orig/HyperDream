#pragma once
#include <cstdint>
#include <cstddef>
// Public LSPosed native API v2 ABI; declarations only, no framework implementation copied.
// https://github.com/LSPosed/LSPosed/blob/master/core/src/main/jni/src/native_api.h
namespace hdls {
using Hook = int (*)(void*, void*, void**);
using Unhook = int (*)(void*);
using Loaded = void (*)(const char*, void*);
struct NativeApi { uint32_t version; Hook hook; Unhook unhook; };
static_assert(offsetof(NativeApi, hook) == sizeof(void*));
static_assert(sizeof(NativeApi) == 3 * sizeof(void*));
inline bool supported(const NativeApi* api) {
    return api && api->version == 2 && api->hook && api->unhook;
}
}
