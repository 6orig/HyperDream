package io.github.hyperdream.module;

import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import java.util.*;

/** Layout/control treatments, not just color overlays. Android approximation; no Apple assets. */
final class StudioAppearance {
    static int size(Context c){return Math.max(0,Math.min(2,prefs(c).getInt("size",0)));}
    static int density(Context c){return Math.max(0,Math.min(2,prefs(c).getInt("density",0)));}
    static boolean reduced(Context c){return prefs(c).getBoolean("reduce_motion",false);}
    static boolean motion(Context c){return !reduced(c)&&android.animation.ValueAnimator.areAnimatorsEnabled();}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("studio_appearance",0);}
    static void dialog(Activity a){
        LinearLayout panel=new LinearLayout(a);panel.setOrientation(LinearLayout.VERTICAL);int padding=dp(a,24);panel.setPadding(padding,padding,padding,padding);
        TextView intro=new TextView(a);intro.setText(R.string.personalization_scope);panel.addView(intro);
        TextView sizeLabel=new TextView(a);sizeLabel.setText(R.string.personalization_size);panel.addView(sizeLabel);
        Spinner size=new Spinner(a);size.setAdapter(ArrayAdapter.createFromResource(a,R.array.reading_sizes,android.R.layout.simple_spinner_dropdown_item));size.setSelection(size(a));panel.addView(size);
        TextView densityLabel=new TextView(a);densityLabel.setText(R.string.personalization_density);panel.addView(densityLabel);
        Spinner density=new Spinner(a);density.setAdapter(ArrayAdapter.createFromResource(a,R.array.layout_densities,android.R.layout.simple_spinner_dropdown_item));density.setSelection(density(a));panel.addView(density);
        CheckBox reduce=new CheckBox(a);reduce.setText(R.string.personalization_reduce_motion);reduce.setChecked(reduced(a));reduce.setMinHeight(dp(a,48));panel.addView(reduce);
        new MaterialAlertDialogBuilder(a).setTitle(R.string.personalization_open).setView(panel).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(R.string.personalization_apply,(dialog,which)->{prefs(a).edit().putInt("size",size.getSelectedItemPosition()).putInt("density",density.getSelectedItemPosition()).putBoolean("reduce_motion",reduce.isChecked()).apply();a.recreate();}).show();
    }
    static void apply(Activity a){
        String theme=StudioThemes.read(a);ViewGroup root=a.findViewById(R.id.card_stack);
        boolean apple=StudioThemes.GLASS.equals(theme),coloros=StudioThemes.COLOROS.equals(theme);
        float font=new float[]{1,1.12f,1.25f}[size(a)];
        walk(a,root,theme,font);
        if(!StudioThemes.MATERIAL.equals(theme)){
            int side=apple?16:coloros?24:18;
            int spacing=new int[]{20,12,28}[density(a)];
            root.setPadding(dp(a,side),dp(a,spacing),dp(a,side),dp(a,32));
            View logo=a.findViewById(R.id.studio_logo);logo.setVisibility(apple?View.GONE:View.VISIBLE);
            TextView brand=a.findViewById(R.id.build_identity);
            brand.setLetterSpacing(apple?0:coloros?.04f:.08f);
            TextView heading=a.findViewById(R.id.studio_heading);
            heading.setTypeface(Typeface.create(apple?"sans-serif":coloros?"sans-serif-medium":"sans-serif",Typeface.BOLD));
            heading.setTextSize((apple?36:coloros?40:32)*font);
            heading.setPadding(0,dp(a,apple?16:24),0,dp(a,8));
            for(int id:new int[]{R.id.page_hypersound,R.id.page_setup,R.id.page_motion,R.id.page_spring,R.id.page_fingerprints,R.id.page_features,R.id.page_icons}){
                MaterialCardView card=a.findViewById(id);card.setRadius(dp(a,apple?12:coloros?32:20));
                if(apple||coloros)groupSections(a,card,apple);
            }
            RadioGroup presets=a.findViewById(R.id.duration_presets);
            if(apple){
                presets.setOrientation(LinearLayout.HORIZONTAL);presets.setPadding(dp(a,3),dp(a,3),dp(a,3),dp(a,3));
                presets.setBackground(round(MaterialColors.getColor(root,com.google.android.material.R.attr.colorSurfaceContainer),dp(a,10)));
                String[] labels={"0.5×","0.75×","1×","1.5×"};
                for(int i=0;i<presets.getChildCount();i++){
                    RadioButton b=(RadioButton)presets.getChildAt(i);b.setText(labels[i]);b.setButtonDrawable((Drawable)null);b.setGravity(Gravity.CENTER);b.setPadding(0,dp(a,10),0,dp(a,10));
                    b.setTextSize(14*font);b.setMinHeight(dp(a,48));b.setLayoutParams(new RadioGroup.LayoutParams(0,-2,1));
                    StateListDrawable bg=new StateListDrawable();bg.addState(new int[]{android.R.attr.state_checked},round(MaterialColors.getColor(root,com.google.android.material.R.attr.colorSurfaceContainerLow),dp(a,8)));bg.addState(new int[]{},round(Color.TRANSPARENT,dp(a,8)));b.setBackground(bg);
                }
            }
            StudioNavigationView nav=a.findViewById(R.id.studio_navigation);
            nav.setItemActiveIndicatorEnabled(!apple);
            FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)nav.getLayoutParams();
            params.height=dp(a,apple?68:coloros?84:76);params.setMargins(dp(a,apple?22:coloros?30:16),0,dp(a,apple?22:coloros?30:16),dp(a,apple?10:16));nav.setLayoutParams(params);
        }else if(density(a)!=0){int pad=dp(a,density(a)==1?12:28);root.setPadding(pad,pad,pad,dp(a,32));}
    }
    private static void walk(Activity a,View view,String theme,float font){
        boolean apple=StudioThemes.GLASS.equals(theme),coloros=StudioThemes.COLOROS.equals(theme);
        if(view instanceof TextView){TextView t=(TextView)view;t.setTextSize(TypedValue.COMPLEX_UNIT_PX,t.getTextSize()*font);
            if(apple){t.setFontFeatureSettings("kern");t.setLetterSpacing(0);t.setLineSpacing(dp(a,2),1.03f);}
            if(coloros)t.setLineSpacing(dp(a,4),1.08f);
        }
        if(view instanceof MaterialButton && (apple||coloros)){
            MaterialButton b=(MaterialButton)view;b.setCornerRadius(dp(a,apple?10:28));b.setMinHeight(dp(a,apple?50:60));
            b.setInsetTop(dp(a,apple?0:4));b.setInsetBottom(dp(a,apple?0:4));
            if(apple){b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));}
            else b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        }
        if(view instanceof MaterialSwitch && (apple||coloros)){
            MaterialSwitch s=(MaterialSwitch)view;s.setThumbIconDrawable(null);s.setTrackDecorationDrawable(null);
            s.setThumbDrawable(round(Color.WHITE,dp(a,20)));s.getThumbDrawable().setBounds(0,0,dp(a,26),dp(a,26));
            GradientDrawable track=round(Color.GRAY,dp(a,20));track.setSize(dp(a,apple?51:48),dp(a,31));s.setTrackDrawable(track);
            GradientDrawable thumb=round(Color.WHITE,dp(a,20));thumb.setSize(dp(a,27),dp(a,27));s.setThumbDrawable(thumb);
            int primary=MaterialColors.getColor(view,com.google.android.material.R.attr.colorPrimary);
            s.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{apple?0xff34c759:primary,0xff85858b}));
            s.setThumbTintList(ColorStateList.valueOf(Color.WHITE));s.setShowText(false);s.setMinHeight(dp(a,56));
        }
        if(view instanceof Slider && (apple||coloros)){
            Slider s=(Slider)view;s.setTrackHeight(dp(a,apple?4:8));s.setThumbRadius(dp(a,apple?12:10));s.setTickVisible(false);
        }
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++)walk(a,g.getChildAt(i),theme,font);}
    }
    private static void groupSections(Activity a,MaterialCardView card,boolean apple){
        if(card.getChildCount()!=1 || !(card.getChildAt(0) instanceof LinearLayout))return;
        LinearLayout content=(LinearLayout)card.getChildAt(0);List<View> children=new ArrayList<>();
        for(int i=0;i<content.getChildCount();i++)children.add(content.getChildAt(i));content.removeAllViews();
        content.setPadding(0,0,0,0);card.setCardBackgroundColor(Color.TRANSPARENT);card.setStrokeWidth(0);
        LinearLayout section=null;
        for(View child:children){
            boolean title=child instanceof TextView && child.isAccessibilityHeading() && child.getBackground()==null;
            if(title||section==null){
                section=new LinearLayout(a);section.setOrientation(LinearLayout.VERTICAL);section.setPadding(dp(a,apple?16:22),dp(a,apple?14:24),dp(a,apple?16:22),dp(a,apple?14:24));
                section.setBackground(round(MaterialColors.getColor(card,com.google.android.material.R.attr.colorSurfaceContainerLow),dp(a,apple?12:28)));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(a,apple?12:18);content.addView(section,lp);
            }
            section.addView(child);
            if(apple && (child instanceof MaterialSwitch || child instanceof MaterialButton)){
                View line=new View(a);line.setBackgroundColor(MaterialColors.getColor(card,com.google.android.material.R.attr.colorOutlineVariant));
                section.addView(line,new LinearLayout.LayoutParams(-1,Math.max(1,dp(a,1))));
            }
        }
    }
    private static GradientDrawable round(int color,float radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private static int dp(Context c,int value){return Math.round(value*c.getResources().getDisplayMetrics().density);}
    private StudioAppearance(){}
}
