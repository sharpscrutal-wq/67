#include <dlfcn.h>
#include <pthread.h>
#include <sys/mman.h>
#include <unistd.h>
#include <fcntl.h>
#include <cstring>
#include <cstdint>
#include <cstdio>
#include <android/log.h>

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "RbxPayload", __VA_ARGS__)
#define SCRIPT "/data/local/tmp/rbxexec.lua"

using LuaState = void*;
using ThrowFn  = void (*)(LuaState, int);
using LoadFn   = int (*)(LuaState, const char*, const char*, size_t, int);
using PcallFn  = int (*)(LuaState, int, int, int);

static ThrowFn  orig_throw;
static LoadFn   luau_load;
static PcallFn  lua_pcall;
static uint8_t* g_tramp;

static void run_file(LuaState L) {
    int fd = open(SCRIPT, O_RDONLY);
    if (fd < 0) { LOG("script tidak ada"); return; }
    static char src[1 << 16];
    ssize_t n = read(fd, src, sizeof src - 1);
    close(fd);
    if (n <= 0) return;
    src[n] = 0;
    if (luau_load(L, "=exec", src, (size_t)n, 0) == 0) lua_pcall(L, 0, 0, 0);
    else LOG("compile gagal");
    unlink(SCRIPT);
}

static void hook_throw(LuaState L, int code) {
    run_file(L);
    orig_throw(L, code);
}

static void* entry(void*) {
    void* rb = dlopen("libroblox.so", RTLD_NOW);
    if (!rb) { LOG("libroblox gagal"); return nullptr; }

    uint8_t* base = (uint8_t*)dlsym(rb, "luau_execute");
    luau_load = (LoadFn)dlsym(rb, "luau_load");
    lua_pcall = (PcallFn)dlsym(rb, "lua_pcall");

    // tanpa dlsym: isi offset dari dump versi APK yang kamu pakai
    if (!luau_load) { LOG("luau_load belum di-offset"); return nullptr; }
    if (!lua_pcall) { LOG("lua_pcall belum di-offset"); return nullptr; }
    if (!base) { LOG("base belum di-offset"); return nullptr; }

    // cari luaD_throw lewat pola prolog (verifikasi manual per versi)
    uint8_t* throw_fn = base;
    for (size_t i = 0; i < 0x20000; i++) {
        if (throw_fn[i] == 0xFD && throw_fn[i + 1] == 0x7B && throw_fn[i + 2] == 0xBF) {
            throw_fn += i; break;
        }
    }
    LOG("luaD_throw ~ %p", throw_fn);

    g_tramp = (uint8_t*)mmap(nullptr, 0x1000, PROT_READ | PROT_WRITE | PROT_EXEC,
                             MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (g_tramp == MAP_FAILED) return nullptr;

    memcpy(g_tramp, throw_fn, 4);
    g_tramp[4] = 0x50; g_tramp[5] = 0x00; g_tramp[6] = 0x00; g_tramp[7] = 0x58; // ldr x16,#8
    g_tramp[8] = 0x00; g_tramp[9] = 0x02; g_tramp[10] = 0x1F; g_tramp[11] = 0xD6; // br x16
    *(uint64_t*)(g_tramp + 12) = (uint64_t)(throw_fn + 4);
    mprotect(g_tramp, 0x1000, PROT_READ | PROT_EXEC);

    orig_throw = (ThrowFn)g_tramp;

    // tulis `b hook_throw` di prolog asli
    int64_t delta = (int64_t)hook_throw - (int64_t)throw_fn;
    uint32_t ins = 0x14000000u | ((uint32_t)((delta >> 2) & 0x03FFFFFF));
    mprotect((void*)((uint64_t)throw_fn & ~0xFFF), 0x1000, PROT_READ | PROT_WRITE | PROT_EXEC);
    *(uint32_t*)throw_fn = ins;
    __builtin___clear_cache((char*)throw_fn, (char*)throw_fn + 4);

    LOG("hook terpasang");
    return nullptr;
}

__attribute__((constructor))
static void boot() {
    pthread_t t;
    pthread_create(&t, nullptr, entry, nullptr);
    pthread_detach(t);
}
