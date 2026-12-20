package local.a10epreview;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class AppIndex {
    static final class Entry {
        final String label, packageName, className;
        Entry(String label, String packageName, String className) {
            this.label=label; this.packageName=packageName; this.className=className;
        }
    }
    static List<Entry> filter(List<Entry> items, String query) { return filter(items,query,null); }
    static List<Entry> filter(List<Entry> items, String query, List<String> recent) {
        String needle=query.trim().toLowerCase(Locale.ROOT);
        List<Entry> result=new ArrayList<>();
        for (Entry e:items) if (e.label.toLowerCase(Locale.ROOT).contains(needle)) result.add(e);
        result.sort((a,b) -> {
            if(recent!=null) {
                int x=recent.indexOf(a.packageName), y=recent.indexOf(b.packageName);
                x=x<0 ? Integer.MAX_VALUE : x; y=y<0 ? Integer.MAX_VALUE : y;
                if(x!=y) return Integer.compare(x,y);
            }
            return a.label.toLowerCase(Locale.ROOT).compareTo(b.label.toLowerCase(Locale.ROOT));
        });
        return result;
    }
    static void move(List<String> items,int from,int direction) {
        int to=from+direction;
        if(from>=0 && from<items.size() && to>=0 && to<items.size() && Math.abs(direction)==1)
            java.util.Collections.swap(items,from,to);
    }
}
