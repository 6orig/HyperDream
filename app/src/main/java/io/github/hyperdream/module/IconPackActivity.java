package io.github.hyperdream.module;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.content.pm.*;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.*;
import java.util.concurrent.*;

/** Explicit icon-pack shortcut workflow, NOT a claim to replace Xiaomi's native icon database. */
public final class IconPackActivity extends AppCompatActivity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView status;
    private ListView list;
    private EditText search;
    private List<IconPackCatalog.Pack> packs=new ArrayList<>();
    private final List<AppIcon> all=new ArrayList<>(), filtered=new ArrayList<>();
    private String selectedPack;
    private int generation;
    static final class AppIcon {
        final ComponentName component; final String label, drawable;
        AppIcon(ComponentName component,String label,String drawable) {this.component=component;this.label=label;this.drawable=drawable;}
    }
    @Override public void onCreate(Bundle state) {
        setTheme(StudioThemes.style(StudioThemes.read(this))); super.onCreate(state);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20),dp(12),dp(20),0);
        setContentView(root);
        TextView title=new TextView(this);title.setText(R.string.icon_packs_title);title.setTextSize(30);root.addView(title);
        TextView explanation=new TextView(this);explanation.setText(R.string.icon_packs_scope); explanation.setPadding(0,dp(12),0,dp(12));root.addView(explanation);
        LinearLayout actions=new LinearLayout(this);
        Button back=button(R.string.icon_packs_back); actions.addView(back,new LinearLayout.LayoutParams(0,-2,1));back.setOnClickListener(v->finish());
        Button refresh=button(R.string.icon_packs_scan);actions.addView(refresh,new LinearLayout.LayoutParams(0,-2,1));refresh.setOnClickListener(v->scan());
        Button remove=button(R.string.icon_packs_disable);actions.addView(remove,new LinearLayout.LayoutParams(0,-2,1));remove.setOnClickListener(v->disableShortcuts());root.addView(actions);
        status=new TextView(this);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(status);
        search=new EditText(this);search.setSingleLine(true);search.setHint(R.string.icon_packs_search);root.addView(search);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int b,int c){filter();} public void afterTextChanged(Editable s){}});
        list=new ListView(this);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        scan();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private Button button(int text){Button b=new Button(this);b.setText(text);b.setAllCaps(false);return b;}
    private boolean alive(int token){return !isFinishing()&&!isDestroyed()&&token==generation;}
    private void scan(){
        int token=++generation;selectedPack=null;all.clear();search.setText("");status.setText(R.string.icon_packs_scanning);
        list.setAdapter(null);
        worker.execute(()->{List<IconPackCatalog.Pack> result;
            try { result=IconPackCatalog.discover(getApplicationContext()); } catch(RuntimeException unavailable) { result=Collections.emptyList(); }
            final List<IconPackCatalog.Pack> found=result;runOnUiThread(()->{
            if(!alive(token))return;packs=found;
            status.setText(found.isEmpty()?getString(R.string.icon_packs_empty):getString(R.string.icon_packs_found,found.size()));
            list.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,found));
            list.setOnItemClickListener((p,v,pos,id)->load(found.get(pos)));
            String requested=getIntent().getStringExtra("pack");
            if(requested!=null){getIntent().removeExtra("pack");for(IconPackCatalog.Pack pack:found)if(pack.packageName.equals(requested)){load(pack);break;}}
        });});
    }
    private void load(IconPackCatalog.Pack pack){
        int token=++generation;status.setText(R.string.icon_packs_loading);list.setAdapter(null);
        worker.execute(()->{
            List<AppIcon> apps=new ArrayList<>();Map<String,String> parsed;String error=null;
            try {
                parsed=IconPackCatalog.mappings(getApplicationContext(),pack.packageName);
                PackageManager pm=getPackageManager();Set<String> seen=new HashSet<>();
                for(ResolveInfo ri:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)) {
                    if(ri.activityInfo==null || !ri.activityInfo.exported || !ri.activityInfo.enabled)continue;
                    ComponentName component=new ComponentName(ri.activityInfo.packageName,ri.activityInfo.name);
                    String drawable=parsed.get(component.flattenToString());
                    if(drawable!=null&&seen.add(component.flattenToString()))apps.add(new AppIcon(component,ri.loadLabel(pm).toString(),drawable));
                }
                apps.sort(Comparator.comparing(a->a.label.toLowerCase(Locale.ROOT)));
            }catch(Exception failed){parsed=Collections.emptyMap();error=failed.getClass().getSimpleName();}
            final Map<String,String> result=parsed;final String failure=error;
            runOnUiThread(()->{if(!alive(token))return;selectedPack=pack.packageName;all.clear();all.addAll(apps);
                status.setText(failure==null?getString(R.string.icon_packs_matches,pack.name,apps.size(),result.size()):getString(R.string.icon_packs_failed,failure));
                filter();list.setOnItemClickListener((p,v,pos,id)->preview(filtered.get(pos)));
            });
        });
    }
    private void filter(){
        if(selectedPack==null||list==null)return;
        String query=search.getText().toString().toLowerCase(Locale.ROOT);filtered.clear();
        for(AppIcon app:all)if(app.label.toLowerCase(Locale.ROOT).contains(query)||app.component.getPackageName().toLowerCase(Locale.ROOT).contains(query))filtered.add(app);
        List<String> rows=new ArrayList<>();for(AppIcon app:filtered)rows.add(app.label+"\n"+app.component.getPackageName());
        list.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,rows));
    }
    private void preview(AppIcon app){
        int token=generation;String pack=selectedPack;
        worker.execute(()->{
            try{Bitmap source=IconPackCatalog.icon(getApplicationContext(),pack,app.drawable);Bitmap bitmap=IconStyle.render(source,IconStyle.shape(this),IconStyle.size(this));runOnUiThread(()->{
                if(!alive(token))return;
                ImageView image=new ImageView(this);image.setImageBitmap(bitmap);image.setAdjustViewBounds(true);image.setMaxHeight(dp(160));image.setPadding(dp(40),dp(24),dp(40),dp(24));
                new MaterialAlertDialogBuilder(this).setTitle(app.label).setView(image).setMessage(R.string.icon_packs_pin_notice)
                    .setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.icon_packs_pin,(d,w)->pin(app,bitmap,pack)).show();
            });}catch(Exception failure){runOnUiThread(()->{if(alive(token))status.setText(getString(R.string.icon_packs_failed,failure.getClass().getSimpleName()));});}
        });
    }
    private void pin(AppIcon app,Bitmap bitmap,String pack){
        ShortcutManager manager=getSystemService(ShortcutManager.class);
        if(manager==null||!manager.isRequestPinShortcutSupported()){status.setText(R.string.icon_packs_unsupported);return;}
        String id=IconPackCatalog.shortcutId(app.component);
        // The shortcut launches an internal dispatcher. Never trust an arbitrary external Intent URI.
        getSharedPreferences("icon_shortcuts",MODE_PRIVATE).edit().putString(id,app.component.flattenToString()).apply();
        Intent target=new Intent(this,IconLaunchActivity.class).setAction(Intent.ACTION_VIEW).putExtra("shortcut_id",id);
        try{
            ShortcutInfo shortcut=new ShortcutInfo.Builder(this,id).setShortLabel(app.label.isEmpty()?app.component.getPackageName():app.label)
                .setIcon(Icon.createWithBitmap(bitmap)).setIntent(target).build();
            boolean existing=false;
            for(ShortcutInfo pinned:manager.getPinnedShortcuts())if(id.equals(pinned.getId())){existing=true;break;}
            if(existing){
                manager.enableShortcuts(Collections.singletonList(id));
                boolean updated=manager.updateShortcuts(Collections.singletonList(shortcut));
                status.setText(updated?R.string.icon_packs_update_requested:R.string.icon_packs_declined);
                return;
            }
            boolean accepted=manager.requestPinShortcut(shortcut,null);
            status.setText(accepted?R.string.icon_packs_requested:R.string.icon_packs_declined);
        }catch(RuntimeException denied){status.setText(getString(R.string.icon_packs_failed,denied.getClass().getSimpleName()));}
    }
    private void disableShortcuts(){
        new MaterialAlertDialogBuilder(this).setTitle(R.string.icon_packs_disable).setMessage(R.string.icon_packs_disable_notice)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{
                ShortcutManager manager=getSystemService(ShortcutManager.class);
                if(manager==null)return;
                List<String> ids=new ArrayList<>();for(ShortcutInfo s:manager.getPinnedShortcuts())if(s.getId().startsWith("pack:"))ids.add(s.getId());
                try{manager.disableShortcuts(ids,getString(R.string.icon_packs_disabled));status.setText(R.string.icon_packs_disabled);}
                catch(RuntimeException failed){status.setText(getString(R.string.icon_packs_failed,failed.getClass().getSimpleName()));}
            }).show();
    }
    @Override protected void onDestroy(){generation++;worker.shutdownNow();super.onDestroy();}
}
