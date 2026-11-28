#include "duration_policy.h"
#include "sha256.h"
#include <cassert>
#include <limits>
#include <string>
int main() {
    using namespace hyperdream;
    assert(matches_sha256("",0,"e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"));
    assert(matches_sha256("abc",3,"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"));
    assert(!matches_sha256("abd",3,"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"));
    std::string million(1000000,'a');
    assert(matches_sha256(million.data(),million.size(),"cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0"));
    Sha256 chunked; for(size_t i=0;i<million.size();i+=100)chunked.update(million.data()+i,100);
    char result[65];chunked.finish(result);
    assert(!std::strcmp(result,"cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0"));
    const char* text="HDD1\n1\n1500\n";
    DurationConfig config=parse_config(text,std::strlen(text));
    assert(valid_config(config) && config.enabled==1 && config.permille==1500);
    assert(scaled_ratio(1,config)==1.5f);
    assert(scaled_ratio(0,config)==0.f);
    assert(scaled_ratio(-1,config)==-1.f);
    assert(scaled_ratio(5,config)==5.f);
    assert(std::isnan(scaled_ratio(std::numeric_limits<float>::quiet_NaN(),config)));
    assert(scaled_ratio(1,DurationConfig{})==1);
    assert(scaled_ratio(1,{kConfigMagic,1,750})==.75f);
    assert(scaled_ratio(1,{0,1,750})==1);
    assert(scaled_ratio(1,{kConfigMagic,1,999})==1);
    for(size_t n=0;n<std::strlen(text);n++)assert(parse_config(text,n).enabled==0);
    for(const char* bad:{"HDD1\n1\n1500\nextra","HDD1\n2\n1500\n","HDD1\n1\n0\n","HDD1\n1\n999\n","HDD1\n1\n1500;id\n","HDD1\n1\nNaN\n"})
        assert(parse_config(bad,std::strlen(bad)).enabled==0);
    assert(kDurationUpdater>=kExecRva && kDurationUpdater+sizeof(kUpdaterPrologue)<kExecRva+kExecSize);
    assert(kRatioField==16);
}
