package io.github.hyperdream.module.sound;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

/** Document picker copies bounded, validated clips; no root, broad storage permission or remote URLs. */
public final class HyperSoundActivity extends Activity {
    private SoundEvent pending;private TextView status;private MediaPlayer preview;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    @Override public void onCreate(Bundle state){super.onCreate(state);
        if(state!=null)pending=SoundEvent.named(state.getString("pending"));
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);int pad=Math.round(20*getResources().getDisplayMetrics().density);root.setPadding(pad,pad,pad,pad);scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());root.setPadding(pad+bars.left,pad+bars.top,pad+bars.right,pad+bars.bottom);return insets;});
        text(root,"HyperSound",28);
        text(root,"Experimental sound-only Xposed hooks. Scope: System Framework (android), System UI, NFC; Camera is optional for Java MediaActionSound. Reboot after enabling the module or changing clips. No animation hooks are installed.\n\nSilent/vibrate, Do Not Disturb and camera sound enforcement take precedence. Boot/screen/fingerprint are extra cues, not replacements for security logic. A configured clip is not proof an OEM trigger is hooked. Unsupported routes keep the original audio.",16);
        Switch master=new Switch(this);master.setText("Enable HyperSound (default off)");master.setChecked(SoundStore.prefs(this).getBoolean("enabled",false));root.addView(master);
        master.setOnCheckedChangeListener((v,checked)->{SoundStore.prefs(this).edit().putBoolean("enabled",checked).apply();});
        status=text(root,"Choose a local clip ≤2 MiB and ≤10 seconds. Changes need a reboot of scoped processes/device. No automatic reboot.",16);status.setTextIsSelectable(true);
        String reports=SoundStore.prefs(this).getString("last_report","No runtime registration report received.");text(root,"Latest process report (historical, not an effect test):\n"+reports,14);
        for(SoundEvent e:SoundEvent.values()){
            text(root,e.title,21);text(root,e.coverage,14);
            if(!e.implemented()){text(root,"Not implemented — no working override claimed.",14);continue;}
            Switch enabled=new Switch(this);enabled.setText("Use imported clip");enabled.setChecked(SoundStore.prefs(this).getBoolean(e.name(),false));root.addView(enabled);
            enabled.setOnCheckedChangeListener((v,on)->{SoundStore.prefs(this).edit().putBoolean(e.name(),on).apply();});
            Button choose=new Button(this);choose.setText("Import "+e.title+" audio");root.addView(choose);choose.setOnClickListener(v->{pending=e;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,41);}catch(ActivityNotFoundException failure){status.setText("No document picker available.");}});
            Button play=new Button(this);play.setText("Preview / stop");root.addView(play);play.setOnClickListener(v->preview(e));
            Button reset=new Button(this);reset.setText("Restore original for "+e.title);root.addView(reset);reset.setOnClickListener(v->{enabled.setChecked(false);SoundStore.prefs(this).edit().putBoolean(e.name(),false).apply();status.setText("Original selected. Reboot to clear process-cached clips. No system audio file was modified.");});
        }
    }
    private TextView text(LinearLayout r,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setPadding(0,12,0,12);r.addView(t);return t;}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);SoundEvent event=pending;pending=null;if(request!=41||result!=RESULT_OK||data==null||event==null)return;
        Uri uri=data.getData();if(uri==null||!"content".equals(uri.getScheme()))return;
        Context app=getApplicationContext();status.setText("Validating imported clip…");worker.execute(()->{File tmp=null;String message;
            try{File dir=new File(app.getFilesDir(),"hypersound");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Storage unavailable");tmp=File.createTempFile("import-",".audio",dir);
                try(InputStream in=app.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException("No data");byte[] buffer=new byte[16384];int n,total=0;while((n=in.read(buffer))!=-1){total+=n;if(total>2*1024*1024)throw new IOException("Clip exceeds 2 MiB");out.write(buffer,0,n);}}
                MediaMetadataRetriever retriever=new MediaMetadataRetriever();try{retriever.setDataSource(tmp.getPath());if(!"yes".equals(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)))throw new IOException("No audio track");String value=retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);long duration=value==null?0:Long.parseLong(value);if(duration<=0||duration>10000)throw new IOException("Duration must be 1–10000 ms");}finally{retriever.release();}
                if(!tmp.renameTo(SoundStore.file(app,event)))throw new IOException("Cannot save");message=event.title+" imported. Enable its switch, then reboot. No runtime effect certified.";
            }catch(Exception failure){message="Import rejected: "+failure.getClass().getSimpleName()+". Previous clip preserved.";}finally{if(tmp!=null)tmp.delete();}
            final String report=message;runOnUiThread(()->{if(!isDestroyed())status.setText(report);});});
    }
    private void preview(SoundEvent e){if(preview!=null){preview.release();preview=null;return;}
        AudioManager audio=getSystemService(AudioManager.class);NotificationManager notifications=getSystemService(NotificationManager.class);
        if(audio==null||notifications==null||audio.getRingerMode()!=AudioManager.RINGER_MODE_NORMAL||notifications.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL){status.setText("Preview respects silent mode and Do Not Disturb.");return;}
        try{preview=new MediaPlayer();preview.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build());preview.setDataSource(SoundStore.file(this,e).getPath());preview.setOnCompletionListener(p->{p.release();if(preview==p)preview=null;});preview.prepare();preview.start();}catch(Exception failure){if(preview!=null)preview.release();preview=null;status.setText("No playable clip imported.");}}
    @Override protected void onSaveInstanceState(Bundle b){if(pending!=null)b.putString("pending",pending.name());super.onSaveInstanceState(b);}
    @Override protected void onStop(){if(preview!=null){preview.release();preview=null;}super.onStop();}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
