#include <jni.h>
#include <elf.h>
#include <dlfcn.h>
#include <fcntl.h>
#include <unistd.h>
#include <sys/ptrace.h>
#include <sys/wait.h>
#include <sys/uio.h>
#include <sys/mman.h>
#include <cstring>
#include <cstdio>
#include <cstdlib>
#include <android/log.h>

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "RbxExec", __VA_ARGS__)
#define BRK_INS 0xd4200000u   // brk #0

// aarch64 user_regs_struct: regs[31] (x30 = LR), sp, pc, pstate
struct Regs { uint64_t x[31], sp, pc, pstate; };

static int g_memfd = -1;

static bool mem_read(pid_t pid, uint64_t addr, void* buf, size_t len) {
    if (g_memfd < 0) {
        char p[64]; snprintf(p, sizeof p, "/proc/%d/mem", pid);
        g_memfd = open(p, O_RDONLY);
        if (g_memfd < 0) return false;
    }
    return pread(g_memfd, buf, len, (off_t)addr) == (ssize_t)len;
}

static uint64_t lib_base(pid_t pid, const char* name) {
    char p[64]; snprintf(p, sizeof p, "/proc/%d/maps", pid);
    FILE* f = fopen(p, "r");
    if (!f) return 0;
    char line[512]; uint64_t out = 0;
    while (fgets(line, sizeof line, f)) {
        if (strstr(line, name) && strstr(line, "r-xp")) {
            out = strtoull(line, nullptr, 16);
            break;
        }
    }
    fclose(f);
    return out;
}

static uint64_t sym_in(pid_t pid, uint64_t base, const char* name) {
    if (!base) return 0;
    Elf64_Ehdr eh{};
    if (!mem_read(pid, base, &eh, sizeof eh)) return 0;
    if (memcmp(eh.e_ident, ELFMAG, 4) != 0) return 0;

    Elf64_Phdr ph{};
    uint64_t dyn = 0, dynsz = 0;
    for (int i = 0; i < eh.e_phnum; i++) {
        if (!mem_read(pid, base + eh.e_phoff + i * sizeof(Elf64_Phdr), &ph, sizeof ph)) return 0;
        if (ph.p_type == PT_DYNAMIC) { dyn = base + ph.p_vaddr; dynsz = ph.p_memsz; break; }
    }
    if (!dyn) return 0;

    uint64_t symtab = 0, strtab = 0, symentsz = 24;
    Elf64_Dyn d{};
    for (uint64_t o = 0; o < dynsz; o += sizeof(Elf64_Dyn)) {
        if (!mem_read(pid, dyn + o, &d, sizeof d)) break;
        if (d.d_tag == DT_NULL) break;
        if (d.d_tag == DT_SYMTAB) symtab = d.d_un.d_ptr;
        if (d.d_tag == DT_STRTAB) strtab = d.d_un.d_ptr;
        if (d.d_tag == DT_SYMENT) symentsz = d.d_un.d_val;
    }
    if (!symtab || !strtab) return 0;

    Elf64_Sym s{};
    char buf[256];
    for (int i = 0; i < 8192; i++) {
        if (!mem_read(pid, symtab + i * symentsz, &s, sizeof s)) break;
        if (!s.st_name || !s.st_value) continue;
        if (!mem_read(pid, strtab + s.st_name, buf, sizeof buf)) break;
        if (strncmp(buf, name, sizeof buf - 1) == 0) return base + s.st_value;
    }
    return 0;
}

static bool call_fn(pid_t pid, uint64_t fn, uint64_t a0, uint64_t a1,
                    uint64_t a2, uint64_t a3, uint64_t lr, uint64_t* ret) {
    Regs r{}; iovec io{&r, sizeof r};
    if (ptrace(PTRACE_GETREGSET, pid, (void*)NT_PRSTATUS, &io) < 0) return false;
    Regs save = r;

    r.x[0] = a0; r.x[1] = a1; r.x[2] = a2; r.x[3] = a3;
    r.pc = fn;
    r.x[30] = lr;   // x30 = link register
    io.iov_base = &r;
    if (ptrace(PTRACE_SETREGSET, pid, (void*)NT_PRSTATUS, &io) < 0) return false;

    ptrace(PTRACE_CONT, pid, nullptr, nullptr);
    int st = 0;
    waitpid(pid, &st, 0);

    iovec ro{&r, sizeof r};
    ptrace(PTRACE_GETREGSET, pid, (void*)NT_PRSTATUS, &ro);
    if (ret) *ret = r.x[0];

    io.iov_base = &save;
    ptrace(PTRACE_SETREGSET, pid, (void*)NT_PRSTATUS, &io);
    return WIFSTOPPED(st);
}

extern "C" JNIEXPORT jint JNICALL
nativeInject(JNIEnv* env, jobject, jint jpid, jstring jpath) {
    pid_t pid = jpid;
    const char* path = env->GetStringUTFChars(jpath, nullptr);

    if (ptrace(PTRACE_ATTACH, pid, nullptr, nullptr) < 0) return -1;
    int st = 0;
    waitpid(pid, &st, 0);
    if (!WIFSTOPPED(st)) return -2;

    g_memfd = -1;
    uint64_t libc = lib_base(pid, "libc.so");
    uint64_t libdl = lib_base(pid, "libdl.so");
    if (!libc) { ptrace(PTRACE_DETACH, pid, 0, 0); return -3; }

    uint64_t p_mmap = sym_in(pid, libc, "mmap");
    uint64_t p_dlopen = sym_in(pid, libdl, "dlopen");
    if (!p_dlopen) p_dlopen = sym_in(pid, libc, "dlopen");
    if (!p_mmap || !p_dlopen) { ptrace(PTRACE_DETACH, pid, 0, 0); return -4; }

    uint64_t page = 0;
    // mmap(NULL, 0x1000, RWX, PRIVATE|ANON, -1, 0)
    if (!call_fn(pid, p_mmap, 0, 0x1000, PROT_READ | PROT_WRITE | PROT_EXEC,
                 MAP_PRIVATE | MAP_ANONYMOUS, 0, &page) || !page) {
        ptrace(PTRACE_DETACH, pid, 0, 0); return -5;
    }

    uint32_t brk = BRK_INS;
    ptrace(PTRACE_POKEDATA, pid, page, brk);

    size_t n = strlen(path) + 1;
    for (size_t i = 0; i < n; i += 8) {
        uint64_t chunk = 0;
        memcpy(&chunk, path + i, (n - i) >= 8 ? 8 : (n - i));
        ptrace(PTRACE_POKEDATA, pid, page + 8 + i, chunk);
    }

    uint64_t handle = 0;
    bool ok = call_fn(pid, p_dlopen, page + 8, RTLD_NOW | RTLD_GLOBAL, 0, 0, page, &handle);
    LOG("dlopen -> %p ok=%d", (void*)handle, ok);

    if (g_memfd >= 0) { close(g_memfd); g_memfd = -1; }
    ptrace(PTRACE_DETACH, pid, 0, 0);
    env->ReleaseStringUTFChars(jpath, path);
    return ok ? 0 : -6;
}
