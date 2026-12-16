package com.typefy.app;
import android.content.SharedPreferences;
import android.graphics.Color;
final class Theme {
  static final String[] NAMES = {"Cokelat", "Gelap", "Kuning", "Putih", "Pink", "Biru", "Hijau", "Ungu", "Merah", "Hitam"};
  // atas, bawah, tombol, teks, tombol fungsi
  static final int[][] C = {
    {0xFF1B1717, 0xFF141010, 0xFF3B3535, 0xFFEDE0DD, 0xFF54453F},
    {0xFF202124, 0xFF17181A, 0xFF3C4043, 0xFFE8EAED, 0xFF50555A},
    {0xFFFFE45C, 0xFFFFB300, 0xFFFFFFFF, 0xFF222222, 0xFFFFF0A8},
    {0xFFF3F3F6, 0xFFE4E5EA, 0xFFFFFFFF, 0xFF202124, 0xFFD9DBE3},
    {0xFFFFD6E6, 0xFFFF9EC4, 0xFFFFFFFF, 0xFF3A2430, 0xFFFFC0DA},
    {0xFFD2ECFF, 0xFF86C3FF, 0xFFFFFFFF, 0xFF1C2A38, 0xFFB6DBFF},
    {0xFFD6F5DC, 0xFF8EDBA0, 0xFFFFFFFF, 0xFF1B3322, 0xFFB7E9C3},
    {0xFFE6D9FF, 0xFFB18CFF, 0xFFFFFFFF, 0xFF2A1E44, 0xFFD2BDFF},
    {0xFFFFD2D2, 0xFFFF8A8A, 0xFFFFFFFF, 0xFF3D1C1C, 0xFFFFB5B5},
    {0xFF000000, 0xFF000000, 0xFF1E1E1E, 0xFFFFFFFF, 0xFF2C2C2C}};
  static final String[] ACC_NAMES = {"Peach", "Kuning", "Merah", "Pink", "Ungu", "Biru", "Tosca", "Hijau", "Oranye", "Putih"};
  static final int[] ACC = {0xFFFFB8A0, 0xFFFFD60A, 0xFFFF5252, 0xFFFF6FA8, 0xFF9B6BFF, 0xFF3D8BFF, 0xFF19C4B4, 0xFF4CD964, 0xFFFF8A1F, 0xFFFFFFFF};
  // atas, bawah, tombol, teks, fungsi, aksen, garis, tombol-2 (dengan penimpaan dari pengguna)
  static int[] get(SharedPreferences p) {
    int[] c = C[p.getInt("theme", 0)], r = new int[8];
    System.arraycopy(c, 0, r, 0, 5);
    r[5] = ACC[p.getInt("accent", 0)]; r[6] = 0xFFFFFFFF; r[7] = c[2];
    for (int i : new int[]{0, 1, 2, 5, 6, 7}) if (p.contains("c" + i)) r[i] = p.getInt("c" + i, r[i]);
    if (p.contains("c0") && !p.contains("c1")) r[1] = r[0];
    if (p.contains("c2")) {
      if (!p.contains("c7")) r[7] = r[2];
      float l = (.299f * Color.red(r[2]) + .587f * Color.green(r[2]) + .114f * Color.blue(r[2])) / 255f;
      r[3] = l > .55f ? 0xFF1E1E1E : 0xFFF5F5F5;
      int a = r[2], b = r[3];
      r[4] = Color.rgb((int) (Color.red(a) * .86f + Color.red(b) * .14f), (int) (Color.green(a) * .86f + Color.green(b) * .14f), (int) (Color.blue(a) * .86f + Color.blue(b) * .14f));
    }
    return r;
  }
}
