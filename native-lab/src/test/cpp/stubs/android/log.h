#pragma once
#define ANDROID_LOG_INFO 4
// Host-only link shim: compile the exact Android native entry without emitting device logs.
inline int __android_log_print(int,const char*,const char*,...) __attribute__((format(printf,3,4)));
inline int __android_log_print(int,const char*,const char*,...) { return 0; }
