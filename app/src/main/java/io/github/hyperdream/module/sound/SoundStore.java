package io.github.hyperdream.module.sound;
import android.content.Context;
import android.os.Bundle;
import java.io.File;
public final class SoundStore {
    public static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("hypersound",Context.MODE_PRIVATE);}
    public static File file(Context c,SoundEvent e){return new File(new File(c.getFilesDir(),"hypersound"),e.name()+".audio");}
    public static Bundle snapshot(Context c){
        Bundle b=new Bundle();b.putBoolean("enabled",prefs(c).getBoolean("enabled",false));
        for(SoundEvent e:SoundEvent.values())if(e.implemented()&&file(c,e).isFile()&&prefs(c).getBoolean(e.name(),false))b.putBoolean(e.name(),true);
        return b;
    }
    private SoundStore(){}
}
