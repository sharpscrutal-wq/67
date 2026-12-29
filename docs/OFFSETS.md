# Cari offset libroblox.so

Payload butuh 3 alamat: `luaD_throw`, `luau_load`, `lua_pcall`.
Ikuti urutan ini. Berhenti begitu satu langkah berhasil.

## Langkah 0 - samakan versi
Offset cuma valid untuk SATU versi APK. Catat versionName dari
`aapt dump badging roblox.apk` dan taruh di payload sebagai penjaga.

## Langkah 1 - cek apakah simbol masih ada (paling sering berhasil)
    unzip -o roblox.apk 'lib/arm64-v8a/libroblox.so' -d work
    readelf --dyn-syms work/lib/arm64-v8a/libroblox.so | grep -E 'luau_load|lua_pcall|luaD_throw'

Kalau ketiganya muncul: SELESAI. Kamu tidak perlu Ghidra, cukup `dlsym`
seperti kode payload sekarang. Loncat ke Langkah 5.

Kalau kosong, lanjut.

## Langkah 2 - buka di Ghidra
Import `libroblox.so`, bahasa `AArch64`, default. Jangan ubah image base.
Tunggu auto-analysis selesai.

## Langkah 3 - luaD_throw lewat xref longjmp
1. Symbol Tree -> cari `longjmp` (kalau ada) atau `_longjmp`.
2. Klik kanan -> References -> Show References to.
3. Calon `luaD_throw` = fungsi kecil yang: memeriksa field `errorJmp`
   (offset ~0x28-0x60 dari x0), lalu memanggil longjmp.
4. Prolog khasnya `stp x29, x30, [sp, #-0x20]!`.
5. Verifikasi: argumen pertama x0 = lua_State, argumen kedua x1 = kode error.

Catat alamatnya.

## Langkah 4 - luau_load lewat cmp #0x1b
1. Search -> Program Text, cari `cmp x3,#0x1`
2. Dari tiap hasil, lihat 6-10 instruksi ke depan. Yang benar punya
   `ldrb w?, [x2]` lalu `cmp w?, #0x1b` (0x1b = LUA_SIGNATURE[0]).
3. Fungsi itu `luau_load`, prolog `stp x29, x30, [sp, #-0x40]!`.

Untuk `lua_pcall`: cari fungsi yang memanggil `luaD_pcall` dengan 5 argumen
dan meng-AND argumen nresults.

## Langkah 5 - hitung offset
    offset = alamat_di_ghidra - image_base

image_base = vaddr PT_LOAD pertama, hampir selalu 0x0. Kalau Ghidra
menampilkan 0x00100000-an, kurangi itu.

Tulis ke payload.cpp:

    constexpr uintptr_t OFF_THROW      = 0x00A1B2C3;
    constexpr uintptr_t OFF_LUAU_LOAD  = 0x00D4E5F6;
    constexpr uintptr_t OFF_PCALL      = 0x00A7B8C9;

## Langkah 6 - verifikasi di HP
Ambil 4 byte pertama tiap fungsi dari Ghidra, taruh di array MAGIC.
Payload membandingkan byte asli sebelum memasang hook. Kalau beda,
log menulis "magic mismatch" dan tidak hook — jadi versi salah tidak
bikin Roblox crash, cuma diam.
