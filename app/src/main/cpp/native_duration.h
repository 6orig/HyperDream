#pragma once
#include "zn_abi.h"
#include <link.h>
void ConfigureNativeDuration(const Api* api, void* handle);
void TryNativeDuration(dl_phdr_info* image);
void NativeDurationCompanion(int fd);
