package local.a10epreview;

import java.util.Arrays;
import java.util.List;

public final class AppIndexTest {
    public static void main(String[] args) {
        List<AppIndex.Entry> all = Arrays.asList(
            new AppIndex.Entry("Termux", "com.termux", "com.termux.Main"),
            new AppIndex.Entry("Settings", "com.settings", "com.settings.Main"),
            new AppIndex.Entry("Tailscale", "com.tailscale", "com.tailscale.Main"));
        List<AppIndex.Entry> result=AppIndex.filter(all,"tai");
        if (result.size()!=1 || !result.get(0).label.equals("Tailscale")) throw new AssertionError("search must ignore case and match label");
        if (AppIndex.filter(all,"DOES_NOT_EXIST").size()!=0) throw new AssertionError("no results must stay empty");
        if (!AppIndex.filter(all,"").get(0).label.equals("Settings")) throw new AssertionError("results should be alphabetized");
        if (!all.get(0).label.equals("Termux")) throw new AssertionError("filter must not mutate its input");
        List<AppIndex.Entry> recent=AppIndex.filter(all,"",Arrays.asList("com.termux","com.tailscale"));
        if (!recent.get(0).label.equals("Termux") || !recent.get(1).label.equals("Tailscale") || !recent.get(2).label.equals("Settings")) throw new AssertionError("recents first, others alphabetical");
        if (!AppIndex.filter(all,"set",Arrays.asList("com.termux")).get(0).label.equals("Settings")) throw new AssertionError("search and recents together");
        java.util.ArrayList<String> order=new java.util.ArrayList<>(Arrays.asList("a","b","c"));
        AppIndex.move(order,1,-1); if(!order.equals(Arrays.asList("b","a","c"))) throw new AssertionError("move up");
        AppIndex.move(order,0,-1); AppIndex.move(order,2,1); if(!order.equals(Arrays.asList("b","a","c"))) throw new AssertionError("boundaries");
        AppIndex.move(order,0,1); if(!order.equals(Arrays.asList("a","b","c"))) throw new AssertionError("move down");
        System.out.println("AppIndex tests passed");
    }
}
