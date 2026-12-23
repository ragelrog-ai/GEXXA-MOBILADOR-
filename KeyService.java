package com.gexxacytrr.ggxa;
import android.accessibilityservice.*; import android.app.AlertDialog; import android.content.*;
import android.graphics.*; import android.os.Build; import android.view.*;
import android.view.accessibility.AccessibilityEvent; import android.widget.*; import java.util.*;

public class KeyService extends AccessibilityService {
  static KeyService me;
  WindowManager wm; TextView ball, cross; LinearLayout menu; SharedPreferences map;
  List<View> marks = new ArrayList<>(); boolean waiting; int crossSize;
  protected void onServiceConnected() { me = this; wm = (WindowManager) getSystemService(WINDOW_SERVICE); }
  public boolean onUnbind(Intent i) { hide(); me = null; return false; }
  public void onAccessibilityEvent(AccessibilityEvent e) {}
  public void onInterrupt() {}

  WindowManager.LayoutParams lp(int x, int y, int flags) {
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.TOP | Gravity.LEFT; p.x = x; p.y = y;
    if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode = 1;
    return p;
  }
  TextView bubble(String s) {
    TextView t = new TextView(this); t.setText(s); t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER);
    t.setBackgroundColor(0xAA4750B0); t.setMinWidth(110); t.setMinHeight(110); return t;
  }
  void drag(View v, Runnable click, Runnable drop) {
    v.setOnTouchListener(new View.OnTouchListener() {
      float dx, dy, sx, sy; boolean moved;
      public boolean onTouch(View view, MotionEvent e) {
        WindowManager.LayoutParams p = (WindowManager.LayoutParams) view.getLayoutParams();
        if (e.getAction() == 0) { sx = e.getRawX(); sy = e.getRawY(); dx = sx - p.x; dy = sy - p.y; moved = false; }
        else if (e.getAction() == 2 && Math.hypot(e.getRawX() - sx, e.getRawY() - sy) > 12) {
          moved = true; p.x = (int)(e.getRawX() - dx); p.y = (int)(e.getRawY() - dy); wm.updateViewLayout(view, p);
        } else if (e.getAction() == 1) { if (moved) drop.run(); else click.run(); }
        return true;
      }
    });
  }

  void show(String pkg) {
    hide(); map = getSharedPreferences("map_" + pkg, 0);
    ball = bubble("GGXA"); drag(ball, this::toggle, () -> {}); wm.addView(ball, lp(0, 200, 0));
  }
  void hide() {
    clearMarks(); closeMenu(); waiting = false;
    if (ball != null) { wm.removeView(ball); ball = null; }
    if (cross != null) { wm.removeView(cross); cross = null; crossSize = 0; }
  }
  void closeMenu() { if (menu != null) { wm.removeView(menu); menu = null; } }
  void clearMarks() { for (View v : marks) wm.removeView(v); marks.clear(); }
  void item(String s, Runnable r) { Button b = new Button(this); b.setText(s); b.setOnClickListener(v -> { closeMenu(); r.run(); }); menu.addView(b); }
  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

  void toggle() {
    if (menu != null) { closeMenu(); return; }
    menu = new LinearLayout(this); menu.setOrientation(LinearLayout.VERTICAL); menu.setBackgroundColor(0xEE20224A);
    item("Tambah tombol", () -> { waiting = true; toast("Tekan tombol keyboard"); });
    item("Edit posisi", () -> { clearMarks(); for (String k : map.getAll().keySet()) mark(Integer.parseInt(k)); });
    item("Selesai edit", this::clearMarks);
    item("Hapus semua tombol", () -> { clearMarks(); map.edit().clear().apply(); });
    item("Crosshair / ukuran", this::crosshair);
    item("Menu utama", () -> { hide(); startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); });
    wm.addView(menu, lp(130, 40, 0));
  }
  void crosshair() {
    if (cross != null) { wm.removeView(cross); cross = null; }
    crossSize = (crossSize + 16) % 64; if (crossSize == 0) return;
    cross = new TextView(this); cross.setText("+"); cross.setTextSize(crossSize); cross.setTextColor(Color.RED);
    WindowManager.LayoutParams p = lp(0, 0, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE); p.gravity = Gravity.CENTER;
    wm.addView(cross, p);
  }
  void mark(int code) {
    TextView m = bubble(KeyEvent.keyCodeToString(code).replace("KEYCODE_", ""));
    String[] xy = map.getString("" + code, "500,400").split(",");
    drag(m, () -> {}, () -> {
      int[] at = new int[2]; m.getLocationOnScreen(at);
      map.edit().putString("" + code, (at[0] + m.getWidth() / 2) + "," + (at[1] + m.getHeight() / 2)).apply();
    });
    marks.add(m); wm.addView(m, lp(Integer.parseInt(xy[0]) - 55, Integer.parseInt(xy[1]) - 55, 0));
  }

  protected boolean onKeyEvent(KeyEvent e) {
    if (ball == null || e.getKeyCode() == KeyEvent.KEYCODE_BACK || e.getKeyCode() == KeyEvent.KEYCODE_HOME
        || e.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP || e.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN) return false;
    String k = "" + e.getKeyCode(); boolean down = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
    if (waiting) { if (down) { waiting = false; if (!map.contains(k)) map.edit().putString(k, "500,400").apply(); clearMarks(); mark(e.getKeyCode()); } return true; }
    if (!marks.isEmpty() || !map.contains(k)) return false;
    if (down) {
      String[] xy = map.getString(k, "").split(","); Path path = new Path();
      path.moveTo(Float.parseFloat(xy[0]), Float.parseFloat(xy[1]));
      dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0, 30)).build(), null, null);
    }
    return true;
  }
}
