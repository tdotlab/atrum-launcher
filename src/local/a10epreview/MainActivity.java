package local.a10epreview;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

public final class MainActivity extends Activity {
    private LinearLayout root, entries;
    private EditText search;
    private List<AppIndex.Entry> apps = new ArrayList<>();
    private boolean viewingApps=false, editingFavorites=false;
    private String editScreen="";
    private final List<String> recentApps = new ArrayList<>();
    private final List<String> favorites = new ArrayList<>();
    private String currentQuery="";
    private final int white=Color.rgb(245,245,245), dim=Color.rgb(165,165,165);
    private final BroadcastReceiver packageChanges=new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            // An update is a removal and an addition; between the two the app only seems gone.
            if(intent.getBooleanExtra(Intent.EXTRA_REPLACING,false) && Intent.ACTION_PACKAGE_REMOVED.equals(intent.getAction())) return;
            refresh();
        }
    };
    /** Reads the installed apps again, and draws the screen again if they changed. */
    private void refresh() {
        if(!loadApps()) return;
        if(viewingApps) showEntries(currentQuery);
        else if(!editingFavorites) showHome();
        else if(editScreen.equals("edit")) showFavoritesEditor();
        else if(editScreen.equals("sort-favorites")) showSortFavorites();
    }

    private int dp(int n) { return Math.round(getResources().getDisplayMetrics().density*n); }
    private TextView text(String value, int sp, int color) {
        TextView v=new TextView(this); v.setText(value); v.setTextColor(color); v.setTextSize(sp); return v;
    }
    private TextView row(String label, Runnable action) {
        TextView v=text(label,20,white); v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMinHeight(dp(56)); v.setPadding(dp(4),0,dp(4),0); v.setFocusable(true);
        v.setOnClickListener(x -> action.run());
        android.util.TypedValue attr=new android.util.TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true)) v.setBackgroundResource(attr.resourceId);
        return v;
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved); getWindow().setStatusBarColor(Color.BLACK); getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        IntentFilter packages=new IntentFilter();
        packages.addAction(Intent.ACTION_PACKAGE_ADDED); packages.addAction(Intent.ACTION_PACKAGE_REMOVED); packages.addAction(Intent.ACTION_PACKAGE_CHANGED); packages.addDataScheme("package");
        if(android.os.Build.VERSION.SDK_INT>=33) registerReceiver(packageChanges,packages,Context.RECEIVER_EXPORTED);
        else registerReceiver(packageChanges,packages);
        loadApps(); loadFavorites(); loadRecentApps(); showHome();
        // Turning the phone starts the activity over: go back to where it was.
        String screen=saved==null ? "" : saved.getString("screen","");
        if(screen.equals("apps")) { showAllApps(); search.setText(saved.getString("query","")); search.setSelection(search.length()); }
        else if(screen.equals("edit")) showFavoritesEditor();
        else if(screen.equals("sort-favorites")) showSortFavorites();
        else if(screen.equals("sort-apps")) showSortApps();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("screen",viewingApps ? "apps" : editingFavorites ? editScreen : ""); out.putString("query",currentQuery);
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if(intent!=null && intent.hasCategory(Intent.CATEGORY_HOME)) {
            if(root!=null) ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
            loadApps(); showHome();
        }
    }
    @Override protected void onDestroy() { unregisterReceiver(packageChanges); super.onDestroy(); }
    @Override protected void onResume() { super.onResume(); refresh(); }
    /** False if nothing changed. */
    private boolean loadApps() {
        PackageManager pm=getPackageManager();
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<AppIndex.Entry> next=new ArrayList<>();
        for (ResolveInfo ri:pm.queryIntentActivities(query,0)) {
            if (ri.activityInfo==null || ri.activityInfo.packageName.equals(getPackageName())) continue;
            String label=String.valueOf(ri.loadLabel(pm));
            next.add(new AppIndex.Entry(label,ri.activityInfo.packageName,ri.activityInfo.name));
        }
        if(AppIndex.same(apps,next)) return false;
        apps=next; return true;
    }
    private void frame() {
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(26),dp(28),dp(26),dp(16)); root.setFocusableInTouchMode(true); setContentView(root);
        // From Android 15 the window runs under the system bars and the keyboard: stay clear of them.
        if(android.os.Build.VERSION.SDK_INT>=35) root.setOnApplyWindowInsetsListener((v,insets) -> {
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(dp(26)+bars.left,dp(28)+bars.top,dp(26)+bars.right,dp(16)+bars.bottom);
            return insets;
        });
    }
    private void open(AppIndex.Entry e) {
        Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(new ComponentName(e.packageName,e.className));
        // Its own task: in ours, the next press of Home would clear the app away.
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(intent);
            AppIndex.set(apps,recentApps,e,false); recentApps.add(0,e.key());
            JSONArray recent=new JSONArray(); for(String name:recentApps) recent.put(name);
            getPreferences(MODE_PRIVATE).edit().putString("recent_apps",recent.toString()).apply();
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this,"Unable to open "+e.label,Toast.LENGTH_SHORT).show(); refresh();
        }
    }
    private void loadRecentApps() {
        try {
            JSONArray array=new JSONArray(getPreferences(MODE_PRIVATE).getString("recent_apps","[]"));
            for(int i=0;i<array.length();i++) {
                String name=array.optString(i,"");
                if(!name.isEmpty() && !recentApps.contains(name)) recentApps.add(name);
            }
        } catch(JSONException e) { Toast.makeText(this,"Could not read recent apps",Toast.LENGTH_SHORT).show(); }
    }
    private void loadFavorites() {
        String saved=getPreferences(MODE_PRIVATE).getString("favorites",null);
        if(saved==null) {
            favorites.add("com.termux"); favorites.add("com.tenrex");
            favorites.add("com.tailscale.ipn"); favorites.add("com.android.settings");
            return;
        }
        try {
            JSONArray array=new JSONArray(saved);
            for(int i=0;i<array.length();i++) {
                String name=array.optString(i,"");
                if(!name.isEmpty() && !favorites.contains(name)) favorites.add(name);
            }
        } catch(JSONException e) { Toast.makeText(this,"Could not read favorites",Toast.LENGTH_SHORT).show(); }
    }
    private void saveFavorites() {
        JSONArray array=new JSONArray(); for(String name:favorites) array.put(name);
        getPreferences(MODE_PRIVATE).edit().putString("favorites",array.toString()).apply();
    }
    private void showHome() {
        viewingApps=false; editingFavorites=false; entries=null; frame();
        TextView title=text("Home",32,white); title.setTypeface(Typeface.DEFAULT,Typeface.NORMAL);
        LinearLayout.LayoutParams heading=new LinearLayout.LayoutParams(-1,-2); heading.bottomMargin=dp(50);
        root.addView(title,heading);
        ScrollView favoritesScroll=new ScrollView(this);
        LinearLayout favoriteRows=new LinearLayout(this); favoriteRows.setOrientation(LinearLayout.VERTICAL);
        favoritesScroll.addView(favoriteRows);
        root.addView(favoritesScroll,new LinearLayout.LayoutParams(-1,0,1));
        for(AppIndex.Entry e:AppIndex.resolve(apps,favorites)) favoriteRows.addView(row(e.label,() -> open(e)));
        TextView edit=row("Edit",this::showFavoritesEditor); edit.setTextColor(dim); edit.setTextSize(16); root.addView(edit);
        TextView all=row("All Apps",this::showAllApps); all.setTextColor(dim); root.addView(all);
    }
    private void showFavoritesEditor() {
        viewingApps=false; editingFavorites=true; editScreen="edit"; entries=null; frame();
        TextView done=row("Done",this::showHome); done.setTextColor(dim); done.setTextSize(16); root.addView(done);
        root.addView(text("Favorites",30,white));
        TextView sortFavorites=row("Sort favorites",this::showSortFavorites); sortFavorites.setTextSize(16); sortFavorites.setTextColor(dim); root.addView(sortFavorites);
        TextView sortApps=row("Sort apps",this::showSortApps); sortApps.setTextSize(16); sortApps.setTextColor(dim); root.addView(sortApps);
        ScrollView scroll=new ScrollView(this); LinearLayout list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        List<AppIndex.Entry> chosen=AppIndex.resolve(apps,favorites);
        for(AppIndex.Entry e:AppIndex.filter(apps,"")) {
            android.widget.CheckBox check=new android.widget.CheckBox(this);
            check.setText(e.label); check.setTextColor(white); check.setTextSize(18); check.setMinHeight(dp(56));
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(white));
            check.setChecked(chosen.contains(e));
            check.setOnCheckedChangeListener((button,checked) -> { AppIndex.set(apps,favorites,e,checked); saveFavorites(); });
            list.addView(check);
        }
    }
    private void showSortFavorites() { showSortFavorites(0); }
    private void showSortFavorites(int position) {
        editingFavorites=true; viewingApps=false; editScreen="sort-favorites"; entries=null; frame();
        TextView back=row("Edit",this::showFavoritesEditor); back.setTextSize(16); back.setTextColor(dim); root.addView(back);
        root.addView(text("Sort favorites",30,white));
        ScrollView scroll=new ScrollView(this); LinearLayout list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        List<AppIndex.Entry> shown=AppIndex.resolve(apps,favorites);
        if(shown.isEmpty()) { TextView empty=text("No favorites selected",16,dim); empty.setPadding(0,dp(20),0,0); list.addView(empty); }
        for(int i=0;i<shown.size();i++) {
            final AppIndex.Entry app=shown.get(i); String label=app.label;
            LinearLayout line=new LinearLayout(this); line.setGravity(Gravity.CENTER_VERTICAL); line.setMinimumHeight(dp(56));
            TextView title=text(label,18,white); title.setMaxLines(2); line.addView(title,new LinearLayout.LayoutParams(0,-2,1));
            TextView up=row("Up",() -> { int y=scroll.getScrollY(); AppIndex.move(apps,favorites,app,-1); saveFavorites(); showSortFavorites(y); });
            up.setTextSize(15); up.setGravity(Gravity.CENTER); up.setMinWidth(dp(48)); up.setContentDescription("Move "+label+" up"); up.setEnabled(i>0); if(i==0) up.setTextColor(dim);
            TextView down=row("Down",() -> { int y=scroll.getScrollY(); AppIndex.move(apps,favorites,app,1); saveFavorites(); showSortFavorites(y); });
            down.setTextSize(15); down.setGravity(Gravity.CENTER); down.setMinWidth(dp(56)); down.setContentDescription("Move "+label+" down"); down.setEnabled(i<shown.size()-1); if(i==shown.size()-1) down.setTextColor(dim);
            line.addView(up); line.addView(down); list.addView(line);
        }
        scroll.post(() -> scroll.scrollTo(0,position));
    }
    private void showSortApps() {
        editingFavorites=true; viewingApps=false; editScreen="sort-apps"; entries=null; frame();
        TextView back=row("Edit",this::showFavoritesEditor); back.setTextSize(16); back.setTextColor(dim); root.addView(back);
        root.addView(text("Sort apps",30,white));
        boolean recent=getPreferences(MODE_PRIVATE).getBoolean("sort_recent",false);
        TextView alpha=row(recent ? "Alphabetical" : "Alphabetical  (selected)",() -> { getPreferences(MODE_PRIVATE).edit().putBoolean("sort_recent",false).apply(); showSortApps(); }); root.addView(alpha);
        TextView rec=row(recent ? "Recently used  (selected)" : "Recently used",() -> { getPreferences(MODE_PRIVATE).edit().putBoolean("sort_recent",true).apply(); showSortApps(); }); root.addView(rec);
        TextView note=text("Recently used counts apps opened here.",14,dim); root.addView(note);
    }
    private void showAllApps() {
        viewingApps=true; currentQuery=""; frame();
        TextView back=row("Home",this::showHome); back.setTextColor(dim); back.setTextSize(16); root.addView(back);
        TextView title=text("Apps",30,white); root.addView(title);
        search=new EditText(this); search.setSingleLine(true); search.setTextColor(white); search.setHintTextColor(dim);
        search.setHint("Tap to search"); search.setTextSize(18); search.setFocusableInTouchMode(true);
        search.setPadding(dp(4),0,dp(4),0); search.setMinHeight(dp(56)); root.addView(search);
        ScrollView scroll=new ScrollView(this); entries=new LinearLayout(this); entries.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(entries); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){ currentQuery=s.toString(); showEntries(currentQuery); }
            public void afterTextChanged(Editable s){}
        });
        root.requestFocus(); showEntries("");
    }
    private void showEntries(String query) {
        if(entries==null)return; entries.removeAllViews();
        boolean recent=getPreferences(MODE_PRIVATE).getBoolean("sort_recent",false);
        List<AppIndex.Entry> shown=AppIndex.filter(apps,query,recent ? recentApps : null);
        if(shown.isEmpty()) { TextView empty=text("No apps found",16,dim); empty.setPadding(dp(4),dp(20),dp(4),0); entries.addView(empty); return; }
        for(AppIndex.Entry e:shown) entries.addView(row(e.label,() -> open(e)));
    }
    @Override public void onBackPressed() {
        if(editingFavorites && !editScreen.equals("edit")) { showFavoritesEditor(); return; }
        if(viewingApps || editingFavorites) { ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0); showHome(); }
        // As the home app there is nothing behind it: leaving would only start it over.
        else if(!getIntent().hasCategory(Intent.CATEGORY_HOME)) super.onBackPressed();
    }
}
