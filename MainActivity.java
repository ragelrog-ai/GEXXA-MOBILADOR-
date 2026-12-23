package com.gexxacytrr.ggxa;
import android.app.*; import android.content.*; import android.content.pm.ResolveInfo;
import android.net.Uri; import android.os.*; import android.provider.Settings;
import android.view.*; import android.widget.*; import java.util.*;

public class MainActivity extends Activity {
  LinearLayout box; TextView rate; int count; long start;
  protected void onResume() { super.onResume(); if (KeyService.me != null) KeyService.me.hide(); home(); }
  void text(String s) { TextView t = new TextView(this); t.setText(s); t.setPadding(0,16,0,16); box.addView(t); }
  Button btn(String s, Runnable r) { Button b = new Button(this); b.setText(s); b.setOnClickListener(v -> r.run()); box.addView(b); return b; }
  void web(String u) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
  void info(String title, String msg) { new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show(); }
  SharedPreferences prefs() { return getSharedPreferences("app", 0); }

  void home() {
    box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(40,40,40,40);
    ScrollView s = new ScrollView(this); s.addView(box); setContentView(s);
    boolean key = false, mouse = false; StringBuilder devs = new StringBuilder();
    for (int id : InputDevice.getDeviceIds()) {
      InputDevice d = InputDevice.getDevice(id); if (d == null || d.isVirtual()) continue;
      if (d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) key = true;
      if ((d.getSources() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) mouse = true;
      devs.append("\n- ").append(d.getName());
    }
    final String list = devs.toString();
    text("GGXA MOBILADOR\nby GEXXACYTRR\nID: " + getPackageName()
      + "\nMouse: " + (mouse ? "terhubung" : "terputus") + "  |  Keyboard: " + (key ? "terhubung" : "terputus")
      + "\nLayanan: " + (KeyService.me != null ? "aktif" : "belum diaktifkan"));
    btn("Aktifkan layanan", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    text("GAME (ketuk = mulai, tahan = hapus)");
    Set<String> games = new HashSet<>(prefs().getStringSet("games", new HashSet<>()));
    for (String pkg : games) {
      String name = pkg;
      try { name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString(); } catch (Exception e) {}
      btn(name, () -> play(pkg)).setOnLongClickListener(v -> { games.remove(pkg); save(games); return true; });
    }
    btn("+ Tambahkan game", () -> add(games));
    btn("Akun / Premium", () -> new AlertDialog.Builder(this)
      .setTitle("1 hari 2k | 1 minggu 4k | 1 bulan 6k\n1 tahun 10k | permanen 30k")
      .setItems(new String[]{"Bayar via WhatsApp", "Saluran WhatsApp"}, (d, i) -> web(i == 0
        ? "https://wa.me/6285155187837?text=Beli%20premium%20GGXA" : "https://whatsapp.com/channel/0029VbAd9tPJpe8YfEl8R034")).show());
    btn("Info perangkat", () -> info("Perangkat", Build.MANUFACTURER + " " + Build.MODEL + "\nAndroid " + Build.VERSION.RELEASE
      + "\nLayar " + getResources().getDisplayMetrics().widthPixels + "x" + getResources().getDisplayMetrics().heightPixels
      + "\nDPI " + getResources().getDisplayMetrics().densityDpi
      + "\nRefresh " + Math.round(getWindowManager().getDefaultDisplay().getRefreshRate()) + " Hz\nInput:" + list));
    rate = new TextView(this); rate.setText("Tes polling rate: gerakkan mouse di layar ini"); box.addView(rate);
  }

  public boolean dispatchGenericMotionEvent(MotionEvent e) {
    if (e.isFromSource(InputDevice.SOURCE_MOUSE) && rate != null) {
      getWindow().getDecorView().requestUnbufferedDispatch(e);
      count += 1 + e.getHistorySize(); long now = SystemClock.uptimeMillis();
      if (now - start >= 1000) { rate.setText("Perkiraan polling rate: " + (count * 1000 / (now - start)) + " Hz"); start = now; count = 0; }
    }
    return super.dispatchGenericMotionEvent(e);
  }

  void save(Set<String> g) { prefs().edit().putStringSet("games", new HashSet<>(g)).apply(); home(); }
  void add(Set<String> games) {
    List<ResolveInfo> apps = getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
    String[] names = new String[apps.size()];
    for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(getPackageManager()).toString();
    new AlertDialog.Builder(this).setItems(names, (d, i) -> { games.add(apps.get(i).activityInfo.packageName); save(games); }).show();
  }
  void play(String pkg) {
    Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
    if (KeyService.me == null) { info("GGXA", "Aktifkan layanan dulu."); return; }
    if (i != null) { startActivity(i); KeyService.me.show(pkg); }
  }
}
