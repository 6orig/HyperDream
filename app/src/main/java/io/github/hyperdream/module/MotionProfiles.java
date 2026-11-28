package io.github.hyperdream.module;

import android.content.Context;
import org.json.*;
import java.util.*;

/** Versioned, bounded, local-only profile snapshots. No shell/native writes during import/load. */
final class MotionProfiles {
    static final int LIMIT=20, MAX_JSON_CHARS=4096;
    final String name;
    final AnimationSettings animation;
    final SpringSettings spring;
    MotionProfiles(String name,AnimationSettings animation,SpringSettings spring){
        if(name==null||name.trim().isEmpty()||name.trim().length()>40)throw new IllegalArgumentException("Invalid name");
        this.name=name.trim();this.animation=animation;this.spring=spring;
    }
    String json() {
        try{return new JSONObject().put("schema",1).put("name",name).put("enabled",animation.enabled)
            .put("scale",animation.durationScale).put("curve",animation.curve).put("delays",animation.scaleDelays)
            .put("springEnabled",spring.enabled).put("response",spring.responseMultiplier).put("damping",spring.damping).toString();}
        catch(JSONException impossible){throw new IllegalArgumentException(impossible);}
    }
    static MotionProfiles parse(String text) throws JSONException {
        if(text==null||text.length()>MAX_JSON_CHARS)throw new JSONException("Too large");
        JSONObject o=new JSONObject(text);
        if(!(o.get("schema") instanceof Number)||o.getDouble("schema")!=1)throw new JSONException("Unknown schema");
        for(String field:new String[]{"enabled","delays","springEnabled"})if(!(o.get(field) instanceof Boolean))throw new JSONException("Expected boolean");
        for(String field:new String[]{"scale","response","damping"})if(!(o.get(field) instanceof Number))throw new JSONException("Expected number");
        float scale=(float)o.getDouble("scale"),response=(float)o.getDouble("response"),damping=(float)o.getDouble("damping");
        if(!Float.isFinite(scale)||AnimationSettings.sanitizeScale(scale)!=scale||!Float.isFinite(response)||response<.5f||response>1.5f
            ||!Float.isFinite(damping)||damping<.5f||damping>1.2f)throw new JSONException("Invalid range");
        if(Math.abs((response-.5f)*20-Math.round((response-.5f)*20))>.001f
            ||Math.abs((damping-.5f)*20-Math.round((damping-.5f)*20))>.001f)throw new JSONException("Unsupported slider increment");
        Object curve=o.get("curve"),name=o.get("name");
        if(!(curve instanceof String)||!curve.equals(AnimationSettings.sanitizeCurve((String)curve))||!(name instanceof String))throw new JSONException("Invalid text");
        try{return new MotionProfiles((String)name,new AnimationSettings(o.getBoolean("enabled"),scale,(String)curve,o.getBoolean("delays")),
            new SpringSettings(o.getBoolean("springEnabled"),response,damping));}catch(IllegalArgumentException bad){throw new JSONException("Invalid name");}
    }
    static List<MotionProfiles> read(Context context){
        List<MotionProfiles> result=new ArrayList<>();
        String raw=context.getSharedPreferences("motion_profiles",0).getString("profiles","[]");
        if(raw==null||raw.length()>LIMIT*MAX_JSON_CHARS)return result;
        try{JSONArray a=new JSONArray(raw);for(int i=0;i<Math.min(LIMIT,a.length());i++)try{result.add(parse(a.getString(i)));}catch(JSONException ignored){}}
        catch(JSONException ignored){}return result;
    }
    static void write(Context context,List<MotionProfiles> profiles){
        if(profiles.size()>LIMIT)throw new IllegalArgumentException("Full");
        JSONArray array=new JSONArray();for(MotionProfiles profile:profiles)array.put(profile.json());
        context.getSharedPreferences("motion_profiles",0).edit().putString("profiles",array.toString()).apply();
    }
    static List<MotionProfiles> builtins(){return Arrays.asList(
        new MotionProfiles("System defaults",new AnimationSettings(false,1),new SpringSettings(false,1,1)),
        new MotionProfiles("Quick · 0.75×",new AnimationSettings(true,.75f),new SpringSettings(false,1,1)),
        new MotionProfiles("Express · 0.5×",new AnimationSettings(true,.5f),new SpringSettings(false,1,1)),
        new MotionProfiles("Unhurried · 1.5×",new AnimationSettings(true,1.5f),new SpringSettings(false,1,1)));
    }
}
