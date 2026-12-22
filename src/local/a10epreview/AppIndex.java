package local.a10epreview;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class AppIndex {
    static final class Entry {
        final String label, packageName, className;
        Entry(String label, String packageName, String className) {
            this.label=label; this.packageName=packageName; this.className=className;
        }
        /** What favorites and recents are saved under: one package can have several icons. */
        String key() { return packageName+"/"+className; }
    }
    /** The app saved under key. Older versions saved the package alone, and an update can rename
     *  the icon's class: both get the package's first icon. Null when it is not installed. */
    static Entry find(List<Entry> items, String key) {
        int slash=key.indexOf('/'); String packageName=slash<0 ? key : key.substring(0,slash);
        Entry first=null;
        for (Entry e:items) {
            if(e.key().equals(key)) return e;
            if(first==null && e.packageName.equals(packageName)) first=e;
        }
        return first;
    }
    /** The installed apps among saved keys, in their order, each once. */
    static List<Entry> resolve(List<Entry> items, List<String> keys) {
        List<Entry> result=new ArrayList<>();
        for (String key:keys) { Entry e=find(items,key); if(e!=null && !result.contains(e)) result.add(e); }
        return result;
    }
    /** Adds or removes an app, whatever it was saved under. */
    static void set(List<Entry> items, List<String> keys, Entry app, boolean on) {
        int at=-1;
        for (int i=keys.size()-1;i>=0;i--) if(find(items,keys.get(i))==app) { at=i; if(!on) keys.remove(i); }
        if(on && at<0) keys.add(app.key());
    }
    static List<Entry> filter(List<Entry> items, String query) { return filter(items,query,null); }
    static List<Entry> filter(List<Entry> items, String query, List<String> recent) {
        String needle=query.trim().toLowerCase(Locale.ROOT);
        List<Entry> result=new ArrayList<>();
        for (Entry e:items) if (e.label.toLowerCase(Locale.ROOT).contains(needle)) result.add(e);
        List<Entry> order=recent==null ? null : resolve(items,recent);
        result.sort((a,b) -> {
            if(recent!=null) {
                int x=order.indexOf(a), y=order.indexOf(b);
                x=x<0 ? Integer.MAX_VALUE : x; y=y<0 ? Integer.MAX_VALUE : y;
                if(x!=y) return Integer.compare(x,y);
            }
            return a.label.toLowerCase(Locale.ROOT).compareTo(b.label.toLowerCase(Locale.ROOT));
        });
        return result;
    }
    /** Swaps an app with the next one up (-1) or down (1) that is installed. The keys of apps that
     *  are not stay where they are, so one that comes back is in its old place. */
    static void move(List<Entry> items,List<String> keys,Entry app,int direction) {
        List<Entry> shown=resolve(items,keys);
        int from=shown.indexOf(app), to=from+direction;
        if(from<0 || to<0 || to>=shown.size()) return;
        java.util.Collections.swap(keys,place(items,keys,app),place(items,keys,shown.get(to)));
    }
    private static int place(List<Entry> items,List<String> keys,Entry app) {
        for (int i=0;i<keys.size();i++) if(find(items,keys.get(i))==app) return i;
        return -1;
    }
    static boolean same(List<Entry> a,List<Entry> b) {
        if(a.size()!=b.size()) return false;
        for (int i=0;i<a.size();i++) if(!a.get(i).key().equals(b.get(i).key()) || !a.get(i).label.equals(b.get(i).label)) return false;
        return true;
    }
}
