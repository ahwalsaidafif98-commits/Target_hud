# Target HUD (proyek Fabric)

Fitur
- 3 gaya: **Default**, **Classic** (latar hitam), **Liquid Glass** (bening, tepi terang, bayangan lembut)
- **Sudut** bisa diatur: 0 = lancip sampai 16 = bulat/pil
- **Ukuran** 50%-200%
- Kartu bisa **digeser** dengan mouse (otomatis menempel ke tengah)
- Pengaturan tampil dengan tema oranye; buka dengan perintah `/targethud`
- Tersimpan di `config/target-hud.json`

## Cara build (Minecraft 1.21.11)
1. Buat proyek di https://fabricmc.net/develop (Minecraft 1.21.11, Mojang mappings, Fabric API dicentang).
2. Salin folder `src/main/java/com/targethud` dan dua file di `src/main/resources` ke proyek itu
   (timpa `fabric.mod.json`, atau gabungkan isinya).
3. `./gradlew build`, hasilnya ada di `build/libs/`.

## Catatan
- Kode ini ditulis tanpa bisa dikompilasi atau dijalankan di sini. Kalau ada error compile, kirim pesannya.
- Bagian yang paling mungkin perlu penyesuaian antar versi hanya: `TargetHudScreen` (tanda tangan
  mouse event), `TargetHudRenderer` (GuiGraphics, PlayerFaceRenderer, `pose()`), `DamageEventMixin`
  (nama method/record paket), dan `Identifier`.
- Untuk 26.x: `GuiGraphics` jadi `GuiGraphicsExtractor`, `render` jadi `extractRenderState`,
  Java 25, dan Loom non-remap.
- Untuk 1.21.8: `Identifier` jadi `ResourceLocation`, event mouse memakai `(double x, double y, int button)`.
