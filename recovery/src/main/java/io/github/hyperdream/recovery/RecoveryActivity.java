package io.github.hyperdream.recovery;
import android.app.*;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.concurrent.*;
import io.github.hyperdream.recoverycore.RecoveryEngine;

/** No root or filesystem work until the user confirms. No hooks/receivers/providers/services. */
public final class RecoveryActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Button action;private TextView status;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(24*getResources().getDisplayMetrics().density);root.setPadding(pad,pad,pad,pad);scroll.addView(root);setContentView(scroll);
        TextView title=text(R.string.title,28);root.addView(title);root.addView(text(R.string.explanation,16));
        action=new Button(this);action.setText(R.string.disable);action.setAllCaps(false);root.addView(action);
        status=text(R.string.initial,16);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);status.setTextIsSelectable(true);root.addView(status);root.addView(text(R.string.manual,15));
        if(state!=null)status.setText(state.getCharSequence("status",getString(R.string.initial)));
        action.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(R.string.confirm).setMessage(R.string.warning).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(R.string.disable,(dialog,which)->runRecovery()).show());
    }
    private TextView text(int resource,int size){TextView t=new TextView(this);t.setText(resource);t.setTextSize(size);int pad=Math.round(12*getResources().getDisplayMetrics().density);t.setPadding(0,pad,0,pad);return t;}
    private void runRecovery(){action.setEnabled(false);status.setText(R.string.working);android.content.Context app=getApplicationContext();worker.execute(()->{String result=RecoveryEngine.disableOwnModule(app);runOnUiThread(()->{if(isFinishing()||isDestroyed())return;action.setEnabled(true);status.setText(result);});});}
    @Override protected void onSaveInstanceState(Bundle out){out.putCharSequence("status",status.getText());super.onSaveInstanceState(out);}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
