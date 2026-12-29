#include <dlfcn.h>
#include <pthread.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <unistd.h>
#include <fcntl.h>
#include <cstring>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <atomic>
#include <android/log.h>

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "RbxPayload", __VA_ARGS__)
#define SCRIPT "/data/local/tmp/rbxexec.lua"
#define MAX_SCRIPT (8u << 20)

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
static std::atomic<bool> g_busy{false};

static constexpr size_t TRAMP_SIZE  = 0x200;
static constexpr int    PROLOG_INSNS = 4;

// ---------- util ----------

static int64_t sext(uint64_t v, int bits) {
    uint64_t m = 1ull << (bits - 1);
    return (int64_t)((v ^ m) - m);
}

static uintptr_t find_base() {
    FILE* f = fopen("/proc/self/maps", "r");
    if (!f) return 0;
    char line[512];
    uintptr_t exact = 0, loose = 0;
    while (fgets(line, sizeof line, f)) {
        if (!strstr(line, "libroblox.so")) continue;
        unsigned long start = 0, off = 0;
        char perms[8] = {0};
        if (sscanf(line, "%lx-%*lx %7s %lx", &start, perms, &off) != 3) continue;
        if (perms[0] != 'r' || perms[2] != 'x') continue;
        if (off == 0) { exact = (uintptr_t)start; break; }
        if (!loose) loose = (uintptr_t)start - (uintptr_t)off;
    }
    fclose(f);
    return exact ? exact : loose;
}

static bool matches(uintptr_t addr, const uint8_t* magic) {
    bool any = false;
    for (int i = 0; i < 4; i++) if (magic[i]) any = true;
    if (!any) return true;   // magic belum diisi
    return memcmp((void*)addr, magic, 4) == 0;
}

// ---------- pembaca script ----------

static const char* script_path() {
    const char* env = std::getenv("RBXEXEC_SCRIPT");
    return (env && *env) ? env : SCRIPT;
}

static void run_file(LuaState L) {
    const char* path = script_path();
    int fd = open(path, O_RDONLY);
    if (fd < 0) { LOG("script tidak ada: %s", path); return; }

    struct stat st;
    size_t cap = 1u << 16;
    if (fstat(fd, &st) == 0 && st.st_size > 0) cap = (size_t)st.st_size + 1;
    if (cap > MAX_SCRIPT) cap = MAX_SCRIPT;

    char* src = (char*)malloc(cap);
    if (!src) { close(fd); LOG("malloc gagal"); return; }

    size_t n = 0;
    while (n < cap - 1) {
        ssize_t r = read(fd, src + n, cap - 1 - n);
        if (r <= 0) break;
        n += (size_t)r;
    }
    close(fd);
    unlink(path);            // sekali pakai, biar throw berikutnya tidak mengulang

    if (n == 0) { free(src); LOG("script kosong"); return; }
    src[n] = 0;

    if (luau_load(L, "=exec", src, n, 0) == 0) lua_pcall(L, 0, 0, 0);
    else LOG("compile gagal");
    free(src);
}

static void hook_throw(LuaState L, int code) {
    bool expected = false;
    if (g_busy.compare_exchange_strong(expected, true)) {
        run_file(L);
        g_busy.store(false);
    }
    orig_throw(L, code);
}

// ---------- relokator prolog ----------

struct Emitter {
    uint8_t* buf;
    size_t cap;
    size_t off;
    bool ok;

    void w32(uint32_t v) {
        if (off + 4 > cap) { ok = false; return; }
        memcpy(buf + off, &v, 4);
        off += 4;
    }
    void w64(uint64_t v) {
        if (off + 8 > cap) { ok = false; return; }
        memcpy(buf + off, &v, 8);
        off += 8;
    }
};

// tiap stub: ldr x16,#8 / br x16 / .quad target
static void emit_abs_jump(Emitter& e, uintptr_t target) {
    e.w32(0x58000050u);   // ldr x16, #8
    e.w32(0xD61F0200u);   // br x16
    e.w64((uint64_t)target);
}

// tiap stub cond: b.inv -> lewati 4 slot / ldr x16,#8 / br x16 / .quad
static void emit_cond_jump(Emitter& e, uint32_t branch_base, uintptr_t target) {
    e.w32(branch_base | (5u << 5));   // imm19 = 5
    e.w32(0x58000050u);               // ldr x16, #8
    e.w32(0xD61F0200u);               // br x16
    e.w64((uint64_t)target);
}

static bool relocate(uint8_t* dst, size_t cap, uintptr_t src, uintptr_t dst_base,
                     size_t* out_len, bool* out_terminal) {
    Emitter e{dst, cap, 0, true};
    bool terminal = false;

    for (int i = 0; i < PROLOG_INSNS; i++) {
        uintptr_t sa = src + (uintptr_t)i * 4;
        uint32_t ins;
        memcpy(&ins, (void*)sa, 4);
        uintptr_t pa = dst_base + e.off;

        if ((ins & 0x9F000000u) == 0x90000000u) {            // adrp
            uint32_t rd = ins & 0x1Fu;
            int64_t imm = sext((ins >> 5) & 0x7FFFFu, 21);
            uintptr_t target = (sa & ~(uintptr_t)0xFFF) + (uintptr_t)(imm << 12);
            int64_t delta = ((int64_t)(target & ~(uintptr_t)0xFFF) -
                             (int64_t)(pa & ~(uintptr_t)0xFFF)) >> 12;
            if (delta < -(1 << 20) || delta > (1 << 20)) return false;
            e.w32(0x90000000u | (((uint32_t)delta & 3u) << 29) |
                  ((((uint32_t)delta >> 2) & 0x7FFFFu) << 5) | rd);
        } else if ((ins & 0x9F000000u) == 0x10000000u) {     // adr
            uint32_t rd = ins & 0x1Fu;
            int64_t imm = sext((ins >> 5) & 0x7FFFFu, 21);
            uintptr_t target = sa + (uintptr_t)imm;
            int64_t delta = (int64_t)target - (int64_t)pa;
            if (delta < -(1 << 20) || delta > (1 << 20)) return false;
            e.w32(0x10000000u | (((uint32_t)delta & 3u) << 29) |
                  ((((uint32_t)delta >> 2) & 0x7FFFFu) << 5) | rd);
        } else if ((ins & 0x3B000000u) == 0x18000000u) {     // ldr literal
            int64_t imm = sext((ins >> 5) & 0x7FFFFu, 19);
            uintptr_t target = sa + (uintptr_t)(imm << 2);
            e.w32((ins & 0xFF00001Fu) | (2u << 5));           // imm19 = 2
            e.w32(0x14000003u);                              // b +3 slot
            e.w64((uint64_t)target);
        } else if ((ins & 0xFC000000u) == 0x14000000u) {     // b
            emit_abs_jump(e, sa + (uintptr_t)(sext(ins & 0x3FFFFFFu, 26) << 2));
            terminal = true;
        } else if ((ins & 0xFC000000u) == 0x94000000u) {     // bl
            e.w32(0x58000070u);                              // ldr x16, #12
            e.w32(0xD63F0200u);                              // blr x16
            e.w32(0x14000003u);                              // b +3 slot
            e.w64((uint64_t)(sa + (uintptr_t)(sext(ins & 0x3FFFFFFu, 26) << 2)));
        } else if ((ins & 0xFF000010u) == 0x54000000u) {     // b.cond
            int64_t imm = sext((ins >> 5) & 0x7FFFFu, 19);
            emit_cond_jump(e, 0x54000000u | ((ins & 0xFu) ^ 1u),
                           sa + (uintptr_t)(imm << 2));
        } else if ((ins & 0x7E000000u) == 0x34000000u) {     // cbz / cbnz
            int64_t imm = sext((ins >> 5) & 0x7FFFFu, 19);
            emit_cond_jump(e, (ins & 0xFF00001Fu) | ((ins & 0x01000000u) ^ 0x01000000u),
                           sa + (uintptr_t)(imm << 2));
        } else if ((ins & 0x7E000000u) == 0x36000000u) {     // tbz / tbnz
            int64_t imm = sext((ins >> 5) & 0x3FFFu, 14);
            uint32_t base = (ins & 0xFFF8001Fu) | ((ins & 0x01000000u) ^ 0x01000000u);
            e.w32(base | (5u << 5));
            e.w32(0x58000050u);
            e.w32(0xD61F0200u);
            e.w64((uint64_t)(sa + (uintptr_t)(imm << 2)));
        } else {                                             // aman apa adanya
            e.w32(ins);
            if ((ins & 0xFFFFFC1Fu) == 0xD65F0000u) terminal = true;  // ret
        }

        if (!e.ok) return false;
        if (terminal) break;
    }

    if (!terminal) {   // kembali ke instruksi setelah prolog
        emit_abs_jump(e, src + (uintptr_t)PROLOG_INSNS * 4);
        if (!e.ok) return false;
    }

    *out_len = e.off;
    *out_terminal = terminal;
    return true;
}

// ---------- pemasangan hook ----------

static bool install_hook(uintptr_t a_throw) {
    g_tramp = (uint8_t*)mmap(nullptr, TRAMP_SIZE, PROT_READ | PROT_WRITE | PROT_EXEC,
                             MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (g_tramp == MAP_FAILED) { LOG("tramp gagal"); g_tramp = nullptr; return false; }

    size_t len = 0;
    bool terminal = false;
    if (!relocate(g_tramp, TRAMP_SIZE, a_throw, (uintptr_t)g_tramp, &len, &terminal)) {
        LOG("prolog tidak bisa direlokasi");
        munmap(g_tramp, TRAMP_SIZE);
        g_tramp = nullptr;
        return false;
    }
    __builtin___clear_cache((char*)g_tramp, (char*)g_tramp + len);
    mprotect(g_tramp, TRAMP_SIZE, PROT_READ | PROT_EXEC);
    orig_throw = (ThrowFn)g_tramp;

    int64_t delta = (int64_t)(uintptr_t)hook_throw - (int64_t)a_throw;
    if (delta < -(1 << 27) || delta > (1 << 27)) {
        LOG("hook terlalu jauh untuk b/branch");
        return false;
    }
    uint32_t ins = 0x14000000u | ((uint32_t)((delta >> 2) & 0x03FFFFFF));
    mprotect((void*)(a_throw & ~(uintptr_t)0xFFF), 0x1000,
             PROT_READ | PROT_WRITE | PROT_EXEC);
    *(uint32_t*)a_throw = ins;
    __builtin___clear_cache((char*)a_throw, (char*)a_throw + 4);

    LOG("hook terpasang di %p, tramp %p (%zu byte)", (void*)a_throw, (void*)g_tramp, len);
    return true;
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
    if (!MAGIC_THROW[0] && !MAGIC_THROW[1] && !MAGIC_THROW[2] && !MAGIC_THROW[3]) {
        LOG("peringatan: magic kosong, penjaga versi nonaktif");
    }

    luau_load = (LoadFn)a_load;
    lua_pcall = (PcallFn)a_pcall;

    install_hook(a_throw);
    return nullptr;
}

__attribute__((constructor))
static void boot() {
    pthread_t t;
    pthread_create(&t, nullptr, entry, nullptr);
    pthread_detach(t);
}
