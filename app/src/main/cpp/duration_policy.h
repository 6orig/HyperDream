#pragma once
#include <cstdint>
#include <cstddef>
#include <cstring>
#include <cmath>
namespace hyperdream {
constexpr uint32_t kConfigMagic=0x48444431;
struct DurationConfig { uint32_t magic=kConfigMagic, enabled=0, permille=1000; };
static_assert(sizeof(DurationConfig)==12);
inline bool valid_scale(uint32_t scale) {return scale>=100 && scale<=10000;}
inline bool valid_config(const DurationConfig& config) {
    return config.magic==kConfigMagic && config.enabled<=1 && valid_scale(config.permille);
}
inline DurationConfig parse_config(const char* text,size_t length) {
    if(!text || length<11 || length>13 || std::memcmp(text,"HDD1\n",5) || text[6]!='\n' || (text[5]!='0' && text[5]!='1') || text[length-1]!='\n')return {};
    uint32_t scale=0;
    if(text[7]=='0')return {};
    for(size_t i=7;i<length-1;i++) {
        if(text[i]<'0' || text[i]>'9')return {};
        scale=scale*10+uint32_t(text[i]-'0');
    }
    return valid_scale(scale)?DurationConfig{kConfigMagic,uint32_t(text[5]-'0'),scale}:DurationConfig{};
}
inline float scaled_ratio(float original,const DurationConfig& config) {
    if(!valid_config(config) || !config.enabled || !std::isfinite(original) || original<0 || original>4) return original;
    return original*(float(config.permille)/1000.f); // 0 stays 0: never re-enable OS-disabled animation.
}
// One independently analysed Rust image. RVAs are NOT used unless both immutable segments match.
constexpr uintptr_t kDurationUpdater=0x7b3e40;
constexpr size_t kRatioField=0x10;
constexpr uintptr_t kReadOnlyRva=0, kExecRva=0x4f1d00;
constexpr size_t kReadOnlySize=0x4edcf8, kExecSize=0x916cd0;
constexpr char kReadOnlyHash[]="98bc15ac58ff9a86b184ade18ffae07810f315ee8979ee359b0713e67c577378";
constexpr char kExecHash[]="af0a8f98148adb237edd8267acb27c83e7681df002d2b6d26955d1a38e734cb1";
constexpr uint32_t kUpdaterPrologue[]={0xd10243ff,0x6d0423e9,0xa9057bfd,0xf90033f7};
}
