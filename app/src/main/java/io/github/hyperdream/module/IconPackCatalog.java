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
        // Eatos packs also have older com.dtaf.alonso.* IDs. This is a discovery hint,
        // not publisher/signature verification. Never execute a discovered package.
        for(ResolveInfo info:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)) {
            if(info.activityInfo!=null && info.activityInfo.exported && info.activityInfo.enabled && eatosFamily(info.activityInfo.packageName)) {
                String pkg=info.activityInfo.packageName;packs.putIfAbsent(pkg,new Pack(info.loadLabel(pm).toString(),pkg));
            }
        }
        List<Pack> result=new ArrayList<>(packs.values());
        result.sort(Comparator.<Pack,Boolean>comparing(p -> !eatosFamily(p.packageName)).thenComparing(p -> p.name.toLowerCase(Locale.ROOT)));
        return result;
    }
    static boolean eatosFamily(String pkg){return pkg!=null&&(pkg.startsWith("com.eatos.")||pkg.startsWith("com.dtaf.alonso."));}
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
        android.util.TypedValue value=new android.util.TypedValue();r.getValue(id,value,true);
        if(value.string==null)throw new IOException("Not an image resource");
        Drawable image;
        if(value.string.toString().endsWith(".xml")) {
            // Avoid arbitrary selector/layer-list/bitmap XML loading unbounded bitmap dependencies.
            try(android.content.res.XmlResourceParser xml=r.getXml(id)) {
                int event;do {event=xml.next();}while(event!=XmlPullParser.START_TAG&&event!=XmlPullParser.END_DOCUMENT);
                if(!"vector".equals(xml.getName()))throw new IOException("Only static vectors or raster icons supported");
            }
            image=r.getDrawable(id,null);
        } else {
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            try(InputStream input=r.openRawResource(id)){BitmapFactory.decodeStream(input,null,bounds);}
            if(bounds.outWidth<=0||bounds.outHeight<=0||(long)bounds.outWidth*bounds.outHeight>16_000_000)throw new IOException("Invalid/oversized icon");
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            while(Math.max(bounds.outWidth,bounds.outHeight)/Math.max(1,options.inSampleSize)>384)options.inSampleSize=Math.max(1,options.inSampleSize)*2;
            Bitmap decoded;
            try(InputStream input=r.openRawResource(id)){decoded=BitmapFactory.decodeStream(input,null,options);}
            if(decoded==null)throw new IOException("Unsupported image");
            Bitmap bitmap=Bitmap.createScaledBitmap(decoded,192,192,true);if(bitmap!=decoded)decoded.recycle();return bitmap;
        }
        Bitmap bitmap=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);
        image.setBounds(0,0,192,192); image.draw(new Canvas(bitmap)); return bitmap;
    }
    static String shortcutId(ComponentName component) {
        return "pack:"+component.flattenToString();
    }
    private IconPackCatalog() {}
}
