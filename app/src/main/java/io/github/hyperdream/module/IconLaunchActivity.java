package io.github.hyperdream.module;

import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.content.pm.*;
import android.widget.Toast;

/** Only dispatches previously user-approved component IDs stored by our shortcut screen. */
public final class IconLaunchActivity extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        try {
            String id=getIntent().getStringExtra("shortcut_id");
            if(id==null||!id.startsWith("pack:")||id.length()>520)return;
            String stored=getSharedPreferences("icon_shortcuts",MODE_PRIVATE).getString(id,null);
            ComponentName component=stored==null?null:ComponentName.unflattenFromString(stored);
            if(component==null||!id.equals(IconPackCatalog.shortcutId(component)))return;
            Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(component);
            ActivityInfo info=getPackageManager().getActivityInfo(component,0);
            if(!info.exported||!info.enabled||!info.applicationInfo.enabled)return;
            boolean launchable=false;
            for(ResolveInfo ri:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(component.getPackageName()),0)){
                if(ri.activityInfo!=null && component.equals(new ComponentName(ri.activityInfo.packageName,ri.activityInfo.name))){launchable=true;break;}
            }
            if(launchable)startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        }catch(RuntimeException|PackageManager.NameNotFoundException unavailable){Toast.makeText(this,R.string.icon_packs_launch_failed,Toast.LENGTH_SHORT).show();}
        finally{finish();}
    }
}
