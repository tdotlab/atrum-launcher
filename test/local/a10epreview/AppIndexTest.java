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
        List<AppIndex.Entry> recent=AppIndex.filter(all,"",Arrays.asList("com.termux","com.tailscale/com.tailscale.Main"));
        if (!recent.get(0).label.equals("Termux") || !recent.get(1).label.equals("Tailscale") || !recent.get(2).label.equals("Settings")) throw new AssertionError("recents first, others alphabetical");
        if (!AppIndex.filter(all,"set",Arrays.asList("com.termux")).get(0).label.equals("Settings")) throw new AssertionError("search and recents together");

        // One package with two icons, and favorites saved both ways: by package (older versions) and by icon.
        AppIndex.Entry phone=new AppIndex.Entry("Phone","com.dialer","com.dialer.Phone"), contacts=new AppIndex.Entry("Contacts","com.dialer","com.dialer.Contacts");
        AppIndex.Entry clock=new AppIndex.Entry("Clock","com.clock","com.clock.Main"), notes=new AppIndex.Entry("Notes","com.notes","com.notes.Main");
        List<AppIndex.Entry> apps=Arrays.asList(phone,contacts,clock,notes);
        check(AppIndex.find(apps,"com.dialer")==phone,"a saved package is its first icon");
        check(AppIndex.find(apps,"com.dialer/com.dialer.Contacts")==contacts,"a saved icon is that icon");
        check(AppIndex.find(apps,"com.clock/com.clock.Old")==clock,"an icon an update renamed is still found");
        check(AppIndex.find(apps,"com.gone")==null,"an uninstalled app is not");

        List<String> keys=new java.util.ArrayList<>(Arrays.asList("com.dialer"));
        AppIndex.set(apps,keys,contacts,true); AppIndex.set(apps,keys,contacts,true);
        check(AppIndex.resolve(apps,keys).equals(Arrays.asList(phone,contacts)),"both icons can be favorites, each once");
        AppIndex.set(apps,keys,phone,false);
        check(AppIndex.resolve(apps,keys).equals(Arrays.asList(contacts)),"removing one leaves the other");
        check(AppIndex.resolve(apps,Arrays.asList("com.dialer","com.dialer/com.dialer.Phone")).size()==1,"one app saved both ways shows once");

        keys=new java.util.ArrayList<>(Arrays.asList("com.clock","com.gone","com.notes","com.dialer"));
        AppIndex.move(apps,keys,notes,-1);
        check(keys.equals(Arrays.asList("com.notes","com.gone","com.clock","com.dialer")),"one press passes an app that is not installed, which keeps its place");
        AppIndex.move(apps,keys,notes,-1); AppIndex.move(apps,keys,phone,1); AppIndex.move(apps,keys,contacts,1);
        check(keys.equals(Arrays.asList("com.notes","com.gone","com.clock","com.dialer")),"the ends, and an app that is no favorite, stay put");
        AppIndex.move(apps,keys,notes,1);
        check(keys.equals(Arrays.asList("com.clock","com.gone","com.notes","com.dialer")),"move down");

        check(AppIndex.same(apps,Arrays.asList(new AppIndex.Entry("Phone","com.dialer","com.dialer.Phone"),contacts,clock,notes)),"the same apps read again");
        check(!AppIndex.same(apps,Arrays.asList(new AppIndex.Entry("Dialer","com.dialer","com.dialer.Phone"),contacts,clock,notes)),"a new label is a change");
        check(!AppIndex.same(apps,all),"other apps are a change");
        System.out.println("AppIndex tests passed");
    }
    private static void check(boolean ok,String what) { if(!ok) throw new AssertionError(what); }
}
