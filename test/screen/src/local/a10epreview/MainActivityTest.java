package local.a10epreview;

import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class MainActivityTest {
    private static final Intent HOME=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    private ShadowPackageManager packages;
    private ActivityController<MainActivity> controller;

    @Before public void setUp() {
        packages=shadowOf(RuntimeEnvironment.getApplication().getPackageManager());
        install("Settings","com.android.settings","Main"); install("Clock","com.clock","Main");
        install("Phone","com.dialer","Phone"); install("Contacts","com.dialer","Contacts");
    }
    private void install(String label,String packageName,String name) {
        ComponentName c=new ComponentName(packageName,packageName+"."+name);
        ActivityInfo a=new ActivityInfo(); a.packageName=packageName; a.name=c.getClassName(); a.nonLocalizedLabel=label;
        a.applicationInfo=new android.content.pm.ApplicationInfo(); a.applicationInfo.packageName=packageName;
        packages.addOrUpdateActivity(a);
        IntentFilter f=new IntentFilter(Intent.ACTION_MAIN); f.addCategory(Intent.CATEGORY_LAUNCHER);
        packages.addIntentFilterForActivity(c,f);
    }
    private MainActivity open(Intent intent) { controller=Robolectric.buildActivity(MainActivity.class,intent).setup(); return controller.get(); }
    private MainActivity open() { return open(HOME); }
    private static void find(View v,List<View> out) {
        out.add(v); if(v instanceof ViewGroup) for(int i=0;i<((ViewGroup)v).getChildCount();i++) find(((ViewGroup)v).getChildAt(i),out);
    }
    private List<View> views() { List<View> all=new ArrayList<>(); find(controller.get().findViewById(android.R.id.content),all); return all; }
    private TextView named(String text) {
        for(View v:views()) if(v instanceof TextView && text.equals(((TextView)v).getText().toString())) return (TextView)v;
        return null;
    }
    private void tap(String text) { TextView v=named(text); assertNotNull(text,v); v.performClick(); }
    private EditText search() { for(View v:views()) if(v instanceof EditText) return (EditText)v; return null; }
    private void packageEvent(String action,String packageName,boolean replacing) {
        RuntimeEnvironment.getApplication().sendBroadcast(new Intent(action,Uri.parse("package:"+packageName)).putExtra(Intent.EXTRA_REPLACING,replacing));
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** Without its own task the app sits on top of the launcher's, and Home (singleTask) clears it away. */
    @Test public void appsOpenInTheirOwnTask() {
        MainActivity a=open(); tap("Settings");
        Intent started=shadowOf(a).getNextStartedActivity();
        assertNotEquals(0,started.getFlags()&Intent.FLAG_ACTIVITY_NEW_TASK);
        assertEquals("com.android.settings",started.getComponent().getPackageName());
    }
    @Test public void backStaysOnTheHomeScreen() { MainActivity a=open(); a.onBackPressed(); assertFalse(a.isFinishing()); }
    @Test public void backLeavesWhenOpenedAsAnApp() {
        MainActivity a=open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)); a.onBackPressed(); assertTrue(a.isFinishing());
    }
    @Test public void eachIconIsItsOwnFavorite() {
        for(String[] pair:new String[][]{{"Phone","Contacts"},{"Contacts","Phone"}}) {
            open().getPreferences(0).edit().clear().commit();
            open(); tap("Edit"); ((CheckBox)named(pair[0])).setChecked(true);
            tap("Done"); assertNotNull(named(pair[0])); assertEquals(null,named(pair[1]));
            open(); assertNotNull("still there after a restart",named(pair[0]));
        }
    }
    @Test public void favoritesOfOlderVersionsAreKept() {
        open().getPreferences(0).edit().putString("favorites","[\"com.clock\",\"com.dialer\"]").putString("recent_apps","[\"com.dialer\"]").commit();
        open(); assertNotNull(named("Clock"));
        assertTrue("one of the package's icons, as before",named("Phone")!=null ^ named("Contacts")!=null);
    }
    @Test public void sortingListsInstalledAppsOnly() {
        open(); tap("Edit"); tap("Sort favorites");
        assertNotNull(named("Settings"));
        for(View v:views()) if(v instanceof TextView) assertFalse(((TextView)v).getText().toString().startsWith("com."));
    }
    @Test public void turningThePhoneKeepsTheSearch() {
        open(); tap("All Apps"); search().setText("clo");
        Bundle state=new Bundle(); controller.saveInstanceState(state).pause().stop().destroy();
        controller=Robolectric.buildActivity(MainActivity.class,HOME).setup(state);
        assertNotNull("still in All Apps",search()); assertEquals("clo",search().getText().toString());
        assertNotNull(named("Clock")); assertEquals(null,named("Settings"));
    }
    @Test public void anAppBeingUpdatedDoesNotRedrawTheScreen() {
        open(); tap("Edit"); TextView before=named("Clock");
        packageEvent(Intent.ACTION_PACKAGE_REMOVED,"com.clock",true); packageEvent(Intent.ACTION_PACKAGE_ADDED,"com.clock",true);
        assertTrue("the list, and its place in it, is untouched",before==named("Clock"));
    }
    @Test public void aNewAppShowsUp() {
        open(); tap("All Apps"); assertEquals(null,named("Notes"));
        install("Notes","com.notes","Main"); packageEvent(Intent.ACTION_PACKAGE_ADDED,"com.notes",false);
        assertNotNull(named("Notes"));
    }
    @Test public void aRemovedFavoriteLeavesTheHomeScreen() {
        open(); assertNotNull(named("Settings"));
        packages.deletePackage("com.android.settings"); packages.removeActivity(new ComponentName("com.android.settings","com.android.settings.Main"));
        packageEvent(Intent.ACTION_PACKAGE_REMOVED,"com.android.settings",false);
        assertEquals(null,named("Settings"));
    }
    @Config(sdk=36) @Test public void staysClearOfTheBarsAndTheKeyboard() {
        MainActivity a=open(); View root=((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0); int bottom=root.getPaddingBottom();
        root.dispatchApplyWindowInsets(new WindowInsets.Builder().setInsets(WindowInsets.Type.navigationBars(),Insets.of(0,0,0,100)).setInsets(WindowInsets.Type.ime(),Insets.of(0,0,0,600)).build());
        assertTrue("All Apps would be under the keyboard",root.getPaddingBottom()>=600); assertTrue(bottom<600);
    }
}
