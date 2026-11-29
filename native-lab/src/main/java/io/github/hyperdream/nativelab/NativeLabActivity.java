package io.github.hyperdream.nativelab;
import android.app.*;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.util.concurrent.*;

/** Separate developer experiment: not the main app, not enabled by opening it, no boot receiver. */
public final class NativeLabActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView status;private Button probe,collect,enable,off;private Spinner scale;
    private boolean admitted;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(20*getResources().getDisplayMetrics().density);root.setPadding(pad,pad,pad,pad);scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(pad+bars.left,pad+bars.top,pad+bars.right,pad+bars.bottom);return insets;});
        text(root,"HyperDream Native Lab · "+BuildConfig.BUILD_ID,26);
        text(root,"DEVELOPER EXPERIMENT — NOT DEVICE-VALIDATED. Separate from the recovery/main app. Only the analysed duration updater is implemented; no native curves, springs or global icon replacement. Do not reinstall the withdrawn ZIP. Disable that old module and reboot first.\n\nThis APK registers an LSPosed native entry. Scope remains com.miui.home only. Its native initializer never hooks the shared spawner. A framework library-load callback must arrive after the process becomes the launcher; otherwise this experiment does nothing and must not broaden hooks to force it.\n\nOpening this app does not request root or enable hooks. No native hook installs without an explicitly prepared, root-owned configuration AND the exact supported image hashes. Do not use on a device without a tested recovery path.",16);
        probe=button(root,"1. Prepare read-only probe",()->confirm(1,1000));
        collect=button(root,"2. Collect current probe evidence (root)",()->collect());
        scale=new Spinner(this);scale.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"0.75× duration","1.5× duration"}));root.addView(scale);
        enable=button(root,"3. Enable experimental duration detour",()->confirm(2,scale.getSelectedItemPosition()==0?750:1500));
        off=button(root,"Save native lab OFF",()->confirm(0,1000));
        status=text(root,"No action requested. Hooks default OFF when the configuration is missing. Prepare the read-only probe, then fully reboot, use Home and return here to collect evidence. A successful build is not proof of injection or visual effect.",16);
        status.setTextIsSelectable(true);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        text(root,"Recovery: disable HyperDream Native Lab in LSPosed and reboot the ENTIRE device. Saving OFF also needs a full reboot to remove any in-memory detour. No automatic reboot, launcher data clearing, firmware changes or root-module installation. Old standalone Launcher Recovery only handles the withdrawn root module; it does not disable this separate APK.\n\nThe probe/enable/OFF commands create or replace ONLY files/hyperdream-native-lab/duration.conf inside the owner's existing launcher data directory. Existing launcher files/layout are not edited or removed. Configuration is root-owned; no Java provider, broadcast bridge or global OS animation setting is used.",15);
        enabled(true);
    }
    private TextView text(LinearLayout root,String text,int size){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setPadding(0,12,0,12);root.addView(v);return v;}
    private Button button(LinearLayout root,String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->action.run());root.addView(b);return b;}
    private void enabled(boolean value){probe.setEnabled(value);collect.setEnabled(value);off.setEnabled(value);scale.setEnabled(value);enable.setEnabled(value&&admitted);}
    private void confirm(int mode,int permille) {
        if(mode==2&&!admitted)return;
        new AlertDialog.Builder(this).setTitle(mode==2?"Install an unverified native detour after reboot?":"Prepare own native-lab config with root?")
            .setMessage("Mode="+mode+", duration="+(permille/1000f)+"×.\n\nWrites only the lab’s new root-owned config directory/file inside com.miui.home’s owner-user files directory. Requires root and SELinux restorecon. No existing launcher files, other modules or global settings are changed.\n\nMode 1 only reads/verifies the native image; mode 2 may change code in the launcher child after exact admission. A match is NOT proof of ABI/backend safety or a visible effect. Native timing can still destabilize Home.\n\nREBOOT THE ENTIRE DEVICE MANUALLY after saving. To recover, disable this APK in LSPosed and reboot. Proceed only with working recovery access.")
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton("Confirm root request",(d,w)->save(mode,permille)).show();
    }
    private void save(int mode,int permille) {
        admitted=false;enabled(false);status.setText("Saving explicit native-lab config…");android.content.Context app=getApplicationContext();
        worker.execute(()->{RootTask.Result r=RootTask.run(app,LabPolicy.command(mode,permille,BuildConfig.BUILD_ID));String report=r.code==0&&r.text.contains(LabPolicy.SAVED)
            ?"Configuration verified on disk. Mode="+mode+". REBOOT THE ENTIRE DEVICE using the power menu. Not proof of injection, detour calls or visible success."
            :"Configuration NOT confirmed; partial changes possible. exit="+r.code+"\n"+r.text;
            runOnUiThread(()->{if(isDestroyed()||isFinishing())return;status.setText(report);enabled(true);});});
    }
    private void collect() {
        admitted=false;enabled(false);status.setText("Collecting bounded current-build/PID evidence…");android.content.Context app=getApplicationContext();
        worker.execute(()->{RootTask.Result r=RootTask.run(app,LabPolicy.REPORT);boolean match=r.code==0&&ProbeEvidence.admits(r.text,BuildConfig.BUILD_ID);
            runOnUiThread(()->{if(isDestroyed()||isFinishing())return;admitted=match;status.setText((match?"Current-process exact profile matched in read-only mode. Experimental duration can now be explicitly prepared; no visual success implied.":"No admissible current-process probe. Keep detours OFF. Do not broaden scope or reinstall the old ZIP.")+"\nexit="+r.code+"\n"+r.text);enabled(true);});});
    }
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
