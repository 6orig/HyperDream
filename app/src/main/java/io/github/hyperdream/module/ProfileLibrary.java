package io.github.hyperdream.module;

import android.app.Activity;
import android.content.*;
import android.text.InputFilter;
import android.widget.*;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.*;

final class ProfileLibrary {
    static void show(Activity activity,Runnable refresh){
        List<MotionProfiles> saved=MotionProfiles.read(activity);
        List<String> labels=new ArrayList<>();labels.add(activity.getString(R.string.profiles_save));labels.add(activity.getString(R.string.profiles_import));
        List<MotionProfiles> builtins=MotionProfiles.builtins();
        for(MotionProfiles p:builtins)labels.add("◇ "+p.name);
        for(MotionProfiles p:saved)labels.add("• "+p.name);
        new MaterialAlertDialogBuilder(activity).setTitle(R.string.profiles_heading)
            .setItems(labels.toArray(new String[0]),(dialog,index)->{
                if(index==0){if(saved.size()>=MotionProfiles.LIMIT){toast(activity,R.string.profiles_limit);return;}
                    EditText name=input(activity,R.string.profiles_name,40);
                    new MaterialAlertDialogBuilder(activity).setTitle(R.string.profiles_save).setView(name).setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(R.string.profiles_save,(d,w)->{
                            try{saved.add(new MotionProfiles(name.getText().toString(),SettingsStore.read(activity),SettingsStore.readSpring(activity)));MotionProfiles.write(activity,saved);toast(activity,R.string.profiles_saved);}
                            catch(IllegalArgumentException bad){toast(activity,R.string.profiles_invalid);}
                        }).show();
                }else if(index==1){
                    if(saved.size()>=MotionProfiles.LIMIT){toast(activity,R.string.profiles_limit);return;}
                    EditText json=input(activity,R.string.profiles_json_hint,MotionProfiles.MAX_JSON_CHARS+1);json.setMinLines(4);
                    new MaterialAlertDialogBuilder(activity).setTitle(R.string.profiles_import).setView(json).setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(R.string.profiles_import,(d,w)->{
                            try{saved.add(MotionProfiles.parse(json.getText().toString()));MotionProfiles.write(activity,saved);toast(activity,R.string.profiles_saved);}
                            catch(Exception bad){toast(activity,R.string.profiles_invalid);}
                        }).show();
                }else{
                    boolean builtin=index<2+builtins.size();int position=index-2-builtins.size();
                    MotionProfiles chosen=builtin?builtins.get(index-2):saved.get(position);
                    String[] options=builtin?new String[]{activity.getString(R.string.profiles_load),activity.getString(R.string.profiles_copy)}
                        :new String[]{activity.getString(R.string.profiles_load),activity.getString(R.string.profiles_copy),activity.getString(R.string.profiles_rename),activity.getString(R.string.profiles_delete)};
                    new MaterialAlertDialogBuilder(activity).setTitle(chosen.name).setItems(options,(d,action)->{
                        if(action==0){
                            new MaterialAlertDialogBuilder(activity).setTitle(R.string.profiles_load).setMessage(R.string.profiles_scope)
                                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.profiles_load,(confirm,w)->{
                                    SettingsStore.write(activity,chosen.animation);SettingsStore.writeSpring(activity,chosen.spring);refresh.run();toast(activity,R.string.profiles_loaded);
                                }).show();
                        }else if(action==1){activity.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(chosen.name,chosen.json()));}
                        else if(action==2){
                            EditText name=input(activity,R.string.profiles_name,40);name.setText(chosen.name);
                            new MaterialAlertDialogBuilder(activity).setTitle(R.string.profiles_rename).setView(name).setNegativeButton(android.R.string.cancel,null)
                                .setPositiveButton(android.R.string.ok,(rename,w)->{try{saved.set(position,new MotionProfiles(name.getText().toString(),chosen.animation,chosen.spring));MotionProfiles.write(activity,saved);}catch(IllegalArgumentException bad){toast(activity,R.string.profiles_invalid);}}).show();
                        }else{
                            new MaterialAlertDialogBuilder(activity).setTitle(R.string.profiles_delete).setMessage(chosen.name).setNegativeButton(android.R.string.cancel,null)
                                .setPositiveButton(R.string.profiles_delete,(remove,w)->{saved.remove(position);MotionProfiles.write(activity,saved);}).show();
                        }
                    }).show();
                }
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private static EditText input(Activity a,int hint,int limit){EditText e=new EditText(a);e.setHint(hint);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});return e;}
    private static void toast(Activity a,int text){Toast.makeText(a,text,Toast.LENGTH_LONG).show();}
    private ProfileLibrary(){}
}
