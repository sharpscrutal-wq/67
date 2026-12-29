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

// ===== ISI DARI docs/OFFSETS.md =====
constexpr uintptr_t OFF_THROW     = 0x0;   // ganti
constexpr uintptr_t OFF_LUAU_LOAD = 0x0;   // ganti
constexpr uintptr_t OFF_PCALL     = 0x0;   // ganti

// 4 byte pertama tiap fungsi, dari Ghidra. Penjaga versi.
static const uint8_t MAGIC_THROW[4]     = { 0, 0, 0, 0 };
static const uint8_t MAGIC_LOAD[4]      = { 0, 0, 0, 0 };
static const uint8_t MAGIC_PCALL[4]     = { 0, 0, 0, 0 };
// =====================================

using LuaState = void*;
using ThrowFn  = void (*)(LuaState, int);
using LoadFn   = int (*)(LuaState, const char*, const char*, size_t, int);
using PcallFn  = int (*)(LuaState, int, int, int);

static ThrowFn  orig_throw;
static LoadFn   luau_load;
static PcallFn  lua_pcall;
static uint8_t* g_tramp;

static uintptr_t find_base() {
    FILE* f = fopen("/proc/self/maps", "r");
    if (!f) return 0;
    char line[512];
    uintptr_t base = 0;
    while (fgets(line, sizeof line, f)) {
        if (strstr(line, "libroblox.so") && strstr(line, "r-xp")) {
            base = (uintptr_t)strtoull(line, nullptr, 16);
            break;
        }
    }
    fclose(f);
    return base;
}

static bool matches(uintptr_t addr, const uint8_t* magic) {
    bool any = false;
    for (int i = 0; i < 4; i++) if (magic[i]) any = true;
    if (!any) return true;   // magic belum diisi
    return memcmp((void*)addr, magic, 4) == 0;
}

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
    uintptr_t base = find_base();
    if (!base) { LOG("libroblox tidak ketemu, Roblox jalan?"); return nullptr; }

    if (!OFF_THROW || !OFF_LUAU_LOAD || !OFF_PCALL) {
        LOG("offset masih 0, isi dulu dari docs/OFFSETS.md");
        return nullptr;
    }

    uintptr_t a_throw = base + OFF_THROW;
    uintptr_t a_load  = base + OFF_LUAU_LOAD;
    uintptr_t a_pcall = base + OFF_PCALL;

    if (!matches(a_throw, MAGIC_THROW) || !matches(a_load, MAGIC_LOAD)
        || !matches(a_pcall, MAGIC_PCALL)) {
        LOG("magic mismatch, versi Roblox beda. tidak di-hook.");
        return nullptr;
    }

    orig_throw = (ThrowFn)(base + OFF_THROW);
    luau_load  = (LoadFn)(base + OFF_LUAU_LOAD);
    lua_pcall  = (PcallFn)(base + OFF_PCALL);

    g_tramp = (uint8_t*)mmap(nullptr, 0x1000, PROT_READ | PROT_WRITE | PROT_EXEC,
                             MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (g_tramp == MAP_FAILED) { LOG("tramp gagal"); return nullptr; }

    memcpy(g_tramp, (void*)a_throw, 4);
    g_tramp[4] = 0x50; g_tramp[5] = 0x00; g_tramp[6] = 0x00; g_tramp[7] = 0x58; // ldr x16,#8
    g_tramp[8] = 0x00; g_tramp[9] = 0x02; g_tramp[10] = 0x1F; g_tramp[11] = 0xD6; // br x16
    *(uint64_t*)(g_tramp + 12) = (uint64_t)(a_throw + 4);
    mprotect(g_tramp, 0x1000, PROT_READ | PROT_EXEC);
    orig_throw = (ThrowFn)g_tramp;

    int64_t delta = (int64_t)(uintptr_t)hook_throw - (int64_t)a_throw;
    if (delta < -(1 << 27) || delta > (1 << 27)) {
        LOG("hook terlalu jauh untuk b/branch");
        return nullptr;
    }
    uint32_t ins = 0x14000000u | ((uint32_t)((delta >> 2) & 0x03FFFFFF));
    mprotect((void*)(a_throw & ~(uintptr_t)0xFFF), 0x1000,
             PROT_READ | PROT_WRITE | PROT_EXEC);
    *(uint32_t*)a_throw = ins;
    __builtin___clear_cache((char*)a_throw, (char*)a_throw + 4);

    LOG("hook terpasang di %p", (void*)a_throw);
    return nullptr;
}

__attribute__((constructor))
static void boot() {
    pthread_t t;
    pthread_create(&t, nullptr, entry, nullptr);
    pthread_detach(t);
}
