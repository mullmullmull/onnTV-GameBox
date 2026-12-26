package com.dustin.gamebox;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Game Box: boots straight to a grid of box art. Select a game to launch it in RetroArch. */
public class MainActivity extends Activity {
    static final String RA_PKG = "com.retroarch.ra32";
    static final String RA_ACTIVITY = "com.retroarch.browser.retroactivity.RetroActivityFuture";
    static final String RA_CORES = "/data/data/" + RA_PKG + "/cores/";
    static final String RA_CONFIG = "/storage/emulated/0/Android/data/" + RA_PKG + "/files/retroarch.cfg";
    static final String ROM_ROOT = "/storage/emulated/0/ROMs/";
    static final String STATE_DIR = "/storage/emulated/0/GameBox/states/";

    private static final String[] SYSTEM_KEYS = {"", "nes", "snes", "md", "pce", "neogeo", "cps2"};
    private static final String[] SYSTEM_LABELS = {"All", "NES", "SNES", "Genesis", "TurboGrafx", "Neo Geo", "CPS-2"};

    private float s;
    private final ArrayList<Game> all = new ArrayList<>();
    private final ArrayList<Game> shown = new ArrayList<>();
    private int filter = 0;
    private GridView grid;
    private TextView info, clock, empty;
    private final TextView[] chips = new TextView[SYSTEM_KEYS.length];
    private File dataDir, artDir, gamesFile;
    private long loadedStamp = -1;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private LruCache<String, Bitmap> cache;
    private SharedPreferences prefs;
    private BaseAdapter adapter;
    private int cellW, cellH;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            clock.setText(new SimpleDateFormat("EEE, MMM d   h:mm a", Locale.US).format(new Date()));
            ui.postDelayed(this, 20000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("gamebox", MODE_PRIVATE);
        s = getResources().getDisplayMetrics().heightPixels / 1080f;
        cache = new LruCache<String, Bitmap>(48 * 1024 * 1024) {
            @Override protected int sizeOf(String k, Bitmap v) { return v.getByteCount(); }
        };
        // The app must create its own folders: ones made over adb are not readable by it.
        dataDir = getExternalFilesDir(null);
        if (dataDir != null) {
            artDir = new File(dataDir, "art");
            artDir.mkdirs();
            gamesFile = new File(dataDir, "games.json");
        }
        new File(STATE_DIR).mkdirs();
        buildUi();
    }

    private int u(float v) { return Math.round(v * s); }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0F1524, 0xFF070A11});
        root.setBackground(bg);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(u(72), u(36), u(72), u(24));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        // Header: title, system chips, clock
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("GAME BOX", 40, 0xFFFFFFFF, true);
        head.addView(title, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        for (int i = 0; i < SYSTEM_KEYS.length; i++) {
            final int idx = i;
            TextView c = chip(SYSTEM_LABELS[i]);
            c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setFilter(idx); } });
            chips[i] = c;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = u(10);
            chipRow.addView(c, lp);
        }
        final ImageView st = new ImageView(this);
        st.setImageResource(getResources().getIdentifier("ic_cog", "drawable", getPackageName()));
        st.setColorFilter(0xFFB9C2D3);
        st.setPadding(u(12), u(12), u(12), u(12));
        st.setFocusable(true);
        st.setClickable(true);
        st.setBackground(chipBg(false, false));
        st.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean f) {
                v.setBackground(chipBg(f, false));
                ((ImageView) v).setColorFilter(f ? 0xFF0E131B : 0xFFB9C2D3);
            }
        });
        st.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openSettings(); } });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(u(64), u(64));
        lp2.leftMargin = u(30);
        chipRow.addView(st, lp2);
        LinearLayout.LayoutParams cr = new LinearLayout.LayoutParams(0, -2, 1f);
        cr.leftMargin = u(40);
        head.addView(chipRow, cr);
        clock = text("", 28, 0xFF9AA6BD, false);
        head.addView(clock, new LinearLayout.LayoutParams(-2, -2));
        col.addView(head, new LinearLayout.LayoutParams(-1, u(80)));

        // Grid
        int cols = 6, gap = u(22);
        int gridW = getResources().getDisplayMetrics().widthPixels - u(144);
        cellW = (gridW - gap * (cols - 1)) / cols;
        cellH = Math.round(cellW * 1.08f);
        grid = new GridView(this);
        grid.setNumColumns(cols);
        grid.setHorizontalSpacing(gap);
        grid.setVerticalSpacing(gap);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        grid.setPadding(u(8), u(16), u(8), u(16));
        grid.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        grid.setVerticalScrollBarEnabled(false);
        grid.setStretchMode(GridView.NO_STRETCH);
        grid.setColumnWidth(cellW);
        grid.setDrawSelectorOnTop(false);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return shown.size(); }
            @Override public Object getItem(int i) { return shown.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) {
                GameCell c = (v instanceof GameCell) ? (GameCell) v : new GameCell(MainActivity.this, cellW, cellH, s);
                bind(c, shown.get(i));
                return c;
            }
        };
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> a, View v, int pos, long id) { launch(shown.get(pos)); }
        });
        grid.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> a, View v, int pos, long id) { updateInfo(pos); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> a) { }
        });
        col.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1f));

        info = text("", 30, 0xFFDCE3F0, true);
        info.setGravity(Gravity.CENTER_VERTICAL);
        col.addView(info, new LinearLayout.LayoutParams(-1, u(56)));

        empty = text("No games found.\nRun push-games.sh from the onnGame folder on your Mac.", 36, 0xFF9AA6BD, false);
        empty.setGravity(Gravity.CENTER);
        empty.setVisibility(View.GONE);
        root.addView(empty, new FrameLayout.LayoutParams(-1, -1));

        setContentView(root);
        refreshChips();
    }

    private TextView text(String t, float px, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, u(px));
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private TextView chip(String label) {
        final TextView c = text(label, 26, 0xFFB9C2D3, true);
        c.setPadding(u(22), u(10), u(22), u(10));
        c.setFocusable(true);
        c.setClickable(true);
        c.setBackground(chipBg(false, false));
        c.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean f) {
                v.setBackground(chipBg(f, v.getTag() != null));
                ((TextView) v).setTextColor(f ? 0xFF0E131B : (v.getTag() != null ? 0xFFFFFFFF : 0xFFB9C2D3));
            }
        });
        return c;
    }

    private GradientDrawable chipBg(boolean focused, boolean active) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(u(30));
        g.setColor(focused ? 0xFF7CB7FF : (active ? 0xFF2D3B5C : 0x00000000));
        return g;
    }

    private void refreshChips() {
        for (int i = 0; i < chips.length; i++) {
            boolean on = i == filter;
            chips[i].setTag(on ? "on" : null);
            boolean f = chips[i].isFocused();
            chips[i].setBackground(chipBg(f, on));
            chips[i].setTextColor(f ? 0xFF0E131B : (on ? 0xFFFFFFFF : 0xFFB9C2D3));
        }
    }

    private void setFilter(int idx) {
        filter = (idx + SYSTEM_KEYS.length) % SYSTEM_KEYS.length;
        applyFilter();
        refreshChips();
        grid.setSelection(0);
    }

    private void applyFilter() {
        shown.clear();
        String key = SYSTEM_KEYS[filter];
        for (Game g : all) if (key.isEmpty() || g.system.equals(key)) shown.add(g);
        adapter.notifyDataSetChanged();
        empty.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
        updateInfo(grid.getSelectedItemPosition());
    }

    private void updateInfo(int pos) {
        if (pos < 0 || pos >= shown.size()) {
            info.setText(shown.size() + " games");
            return;
        }
        Game g = shown.get(pos);
        info.setText(g.title + "   \u00B7   " + Game.systemName(g.system) + "   \u00B7   " + (pos + 1) + " of " + shown.size());
    }

    private void bind(final GameCell c, Game g) {
        c.label.setText(g.title);
        c.artKey = g.art;
        c.setBitmap(null);
        if (g.art == null || g.art.isEmpty()) return;
        Bitmap hit = cache.get(g.art);
        if (hit != null) { c.setBitmap(hit); return; }
        final String key = g.art;
        pool.execute(new Runnable() {
            @Override public void run() {
                final Bitmap bm = decode(key);
                if (bm == null) return;
                cache.put(key, bm);
                ui.post(new Runnable() {
                    @Override public void run() { if (key.equals(c.artKey)) c.setBitmap(bm); }
                });
            }
        });
    }

    private Bitmap decode(String name) {
        if (artDir == null) return null;
        try (InputStream in = new FileInputStream(new File(artDir, name))) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeStream(in, null, o);
        } catch (Exception e) {
            return null;
        }
    }

    /** Reads games.json (title, system, file, core, art). Reloads only if the file changed. */
    private void loadGames() {
        long stamp = (gamesFile != null && gamesFile.exists()) ? gamesFile.lastModified() : 0;
        if (stamp == loadedStamp) return;
        loadedStamp = stamp;
        all.clear();
        if (stamp != 0) {
            try (InputStream in = new FileInputStream(gamesFile)) {
                byte[] buf = new byte[(int) gamesFile.length()];
                int n = 0;
                while (n < buf.length) { int r = in.read(buf, n, buf.length - n); if (r < 0) break; n += r; }
                JSONArray arr = new JSONArray(new String(buf, 0, n, "UTF-8"));
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    all.add(new Game(o.getString("title"), o.getString("system"), o.getString("file"),
                            o.getString("core"), o.optString("art", "")));
                }
            } catch (Exception e) {
                Toast.makeText(this, "Could not read games.json: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
        cache.evictAll();
        applyFilter();
    }

    /** RetroArch auto-saves to <rom name>.state.auto when a game is closed. If one exists, ask first. */
    private void launch(final Game g) {
        String base = g.file.contains(".") ? g.file.substring(0, g.file.lastIndexOf('.')) : g.file;
        final File sf = new File(STATE_DIR + base + ".state.auto");
        if (!sf.exists()) { doLaunch(g); return; }
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(g.title)
                .setMessage("Pick up where you left off?")
                .setPositiveButton("Resume", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { doLaunch(g); }
                })
                .setNegativeButton("Start fresh", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { sf.delete(); doLaunch(g); }
                })
                .show();
    }

    private void doLaunch(Game g) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.setComponent(new ComponentName(RA_PKG, RA_ACTIVITY));
            i.putExtra("ROM", ROM_ROOT + g.system + "/" + g.file);
            i.putExtra("LIBRETRO", RA_CORES + g.core + "_libretro_android.so");
            i.putExtra("CONFIGFILE", RA_CONFIG);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            prefs.edit().putString("last", g.file).apply();
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Could not start RetroArch: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(this, "Settings unavailable", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadGames();
        ui.removeCallbacks(tick);
        ui.post(tick);
        // Put the cursor on the last game played.
        String last = prefs.getString("last", null);
        if (last != null && grid.getSelectedItemPosition() <= 0) {
            for (int i = 0; i < shown.size(); i++) {
                if (shown.get(i).file.equals(last)) { grid.setSelection(i); break; }
            }
        }
        grid.requestFocus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        ui.removeCallbacks(tick);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            switch (e.getKeyCode()) {
                case KeyEvent.KEYCODE_BUTTON_R1: setFilter(filter + 1); return true;
                case KeyEvent.KEYCODE_BUTTON_L1: setFilter(filter - 1); return true;
                case KeyEvent.KEYCODE_BUTTON_A:
                    if (grid.hasFocus() && grid.getSelectedItemPosition() >= 0) {
                        launch(shown.get(grid.getSelectedItemPosition()));
                        return true;
                    }
                    break;
                case KeyEvent.KEYCODE_BACK:
                    return true; // this is the home screen: Back does nothing
                default:
                    break;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onBackPressed() { /* stay home */ }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setFilter(0);
        grid.requestFocus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdown();
    }
}
