package io.github.hyperdream.module;

import android.content.*;
import android.content.pm.*;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.util.*;

/** Reads public pack resources only. Never loads pack code or requests broad package visibility. */
final class IconPackCatalog {
    static final String[] ACTIONS = {"org.adw.launcher.THEMES", "com.gau.go.launcherex.theme", "com.novalauncher.THEME"};
    static final int MAX_ENTRIES = 30000, MAX_XML_BYTES = 2 * 1024 * 1024;
    static final class Pack {
        final String name, packageName;
        Pack(String name, String packageName) { this.name=name; this.packageName=packageName; }
        @Override public String toString() { return name + "\n" + packageName; }
    }
    static List<Pack> discover(Context context) {
        PackageManager pm=context.getPackageManager();
        Map<String,Pack> packs=new TreeMap<>();
        for(String action:ACTIONS) for(ResolveInfo info:pm.queryIntentActivities(new Intent(action),0)) {
            if(info.activityInfo==null || !info.activityInfo.enabled || !info.activityInfo.exported) continue;
            String pkg=info.activityInfo.packageName;
            packs.put(pkg,new Pack(info.loadLabel(pm).toString(),pkg));
        }
        List<Pack> result=new ArrayList<>(packs.values());
        result.sort(Comparator.comparing(p -> p.name.toLowerCase(Locale.ROOT)));
        return result;
    }
    static String normalize(String value) {
        if(value==null || value.length()>512 || !value.startsWith("ComponentInfo{") || !value.endsWith("}")) return null;
        ComponentName component=ComponentName.unflattenFromString(value.substring(14,value.length()-1));
        return component==null?null:component.flattenToString();
    }
    static Map<String,String> parse(XmlPullParser xml) throws Exception {
        Map<String,String> result=new LinkedHashMap<>();
        int events=0;
        while(xml.next()!=XmlPullParser.END_DOCUMENT) {
            if(++events>MAX_ENTRIES*8) throw new IOException("Too many XML events");
            if(xml.getEventType()!=XmlPullParser.START_TAG || !"item".equals(xml.getName())) continue;
            if(result.size()>=MAX_ENTRIES) throw new IOException("Too many icons");
            String key=normalize(xml.getAttributeValue(null,"component"));
            String drawable=xml.getAttributeValue(null,"drawable");
            if(key!=null && drawable!=null && drawable.matches("[a-zA-Z_][a-zA-Z0-9_]{0,127}")) result.putIfAbsent(key,drawable);
        }
        return result;
    }
    static Map<String,String> mappings(Context context,String pkg) throws Exception {
        Resources resources=context.getPackageManager().getResourcesForApplication(pkg);
        int id=resources.getIdentifier("appfilter","xml",pkg);
        if(id!=0) try(android.content.res.XmlResourceParser xml=resources.getXml(id)) { return parse(xml); }
        try(InputStream raw=resources.getAssets().open("appfilter.xml")) {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream(); byte[] buffer=new byte[4096]; int count;
            while((count=raw.read(buffer))!=-1) {
                if(bytes.size()+count>MAX_XML_BYTES) throw new IOException("Icon mapping too large");
                bytes.write(buffer,0,count);
            }
            XmlPullParser xml=Xml.newPullParser();
            xml.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,false);
            xml.setInput(new ByteArrayInputStream(bytes.toByteArray()),"UTF-8");
            return parse(xml);
        }
    }
    static Bitmap icon(Context context,String pack,String drawable) throws Exception {
        Resources r=context.getPackageManager().getResourcesForApplication(pack);
        int id=r.getIdentifier(drawable,"drawable",pack);
        if(id==0) id=r.getIdentifier(drawable,"mipmap",pack);
        if(id==0) throw new IOException("Mapped drawable missing");
        Drawable image=r.getDrawable(id,null);
        Bitmap bitmap=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);
        image.setBounds(0,0,192,192); image.draw(new Canvas(bitmap)); return bitmap;
    }
    static String shortcutId(ComponentName component) {
        return "pack:"+component.flattenToString();
    }
    private IconPackCatalog() {}
}
