package org.archruud.screenrecords;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int NOTIFY=20,CAPTURE=21,MIC_PERMISSION=22;
    private static final int BG=0xff111827,BLUE=0xff93c5fd,GREEN=0xff167b3d,RED=0xffba2222,GRAY=0xff374151;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private Button toggle,open,share,folderButton;
    private CheckBox microphone;
    private RecordingRules.Folder folder=RecordingRules.Folder.CAMERA;
    private RecordingRules.Folder pendingFolder=RecordingRules.Folder.CAMERA;
    private boolean pendingMic,resumed;
    private Intent approvedStart;
    private TextView status,last;
    private boolean waitingConsent,waitingPermission,launching;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        LocaleManager lm=getSystemService(LocaleManager.class);
        if(lm.getApplicationLocales().isEmpty()){
            lm.setApplicationLocales(LocaleList.forLanguageTags("en"));
        }
        folder=RecordingRules.Folder.fromKey(getSharedPreferences("screenrecords_settings",MODE_PRIVATE).getString("folder","CAMERA"));
        if(state!=null){
            waitingConsent=state.getBoolean("consent");waitingPermission=state.getBoolean("permission");
            if(waitingConsent||waitingPermission){
                pendingMic=state.getBoolean("pending_mic",false);
                pendingFolder=RecordingRules.Folder.fromKey(state.getString("pending_folder"));
            }
        }
        RecorderService.channels(this);
        build();
        if(state==null)handleIntent(getIntent());
    }
    @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleIntent(i);}
    private void handleIntent(Intent i){
        if(i!=null&&RecorderTile.ACTION_TILE_START.equals(i.getAction())){
            i.setAction(null);setIntent(i);ui.post(()->requestStart(false));
        }
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putBoolean("consent",waitingConsent);state.putBoolean("permission",waitingPermission);
        // Preserve only the current permission/consent request, never a future mic preference.
        if(waitingConsent||waitingPermission){
            state.putBoolean("pending_mic",pendingMic);state.putString("pending_folder",pendingFolder.name());
        }
        super.onSaveInstanceState(state);
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(int string,int sp,int color){
        TextView t=new TextView(this);t.setText(string);t.setTextSize(sp);t.setTextColor(color);return t;
    }
    private void add(LinearLayout parent,View v,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(v,p);
    }
    private Button button(int text,Runnable action){
        Button b=new Button(this);b.setText(text);b.setTextSize(16);b.setAllCaps(false);
        b.setTextColor(Color.WHITE);b.setPadding(dp(16),dp(14),dp(16),dp(14));b.setMinHeight(dp(52));
        paint(b,GRAY);b.setOnClickListener(v->action.run());return b;
    }
    private void paint(Button b,int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));b.setBackground(d);}
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(BG);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(panel);
        panel.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(dp(22)+i.left,dp(24)+i.top,dp(22)+i.right,dp(24)+i.bottom);return insets;
        });
        panel.setPadding(dp(22),dp(24),dp(22),dp(24));
        TextView title=label(R.string.title,30,BLUE);title.setTypeface(null,android.graphics.Typeface.BOLD);add(panel,title,0);
        folderButton=button(R.string.folder,this::chooseFolder);add(panel,folderButton,14);
        microphone=new CheckBox(this);microphone.setText(R.string.microphone_option);microphone.setTextSize(16);
        microphone.setTextColor(Color.WHITE);microphone.setChecked(false);add(panel,microphone,8);
        add(panel,label(R.string.microphone_hint,14,0xffcbd5e1),2);
        status=label(R.string.idle,19,0xff86efac);add(panel,status,24);
        toggle=button(R.string.start,()->{
            RecordingRules.Phase p=RecorderService.phase();
            if(p==RecordingRules.Phase.IDLE)requestStart(true);
            else if(p!=RecordingRules.Phase.STOPPING)RecorderService.stopFromUi();
        });
        toggle.setTextSize(21);toggle.setMinHeight(dp(88));add(panel,toggle,12);
        add(panel,button(R.string.add_tile,this::addTile),18);
        add(panel,label(R.string.last_video,15,0xffcbd5e1),24);
        last=label(R.string.no_last,15,Color.WHITE);add(panel,last,8);
        open=button(R.string.open_last,()->useVideo(false));add(panel,open,10);
        share=button(R.string.share_last,()->useVideo(true));add(panel,share,8);
        add(panel,button(R.string.language,this::language),20);
        add(panel,button(R.string.settings_notifications,this::notificationSettings),8);
        add(panel,label(R.string.privacy,14,0xff94a3b8),16);
        setContentView(scroll);panel.requestApplyInsets();update();
    }
    private boolean setupBusy(){
        return waitingConsent||waitingPermission||launching||approvedStart!=null||RecorderService.phase()!=RecordingRules.Phase.IDLE;
    }
    private void chooseFolder(){
        if(setupBusy())return;
        RecordingRules.Folder[] choices=RecordingRules.Folder.values();
        String[] paths=new String[choices.length];
        for(int n=0;n<choices.length;n++)paths[n]=choices[n].path;
        new AlertDialog.Builder(this).setTitle(R.string.folder_title)
            .setSingleChoiceItems(paths,folder.ordinal(),(d,n)->{
                if(!setupBusy()){
                    folder=choices[n];
                    getSharedPreferences("screenrecords_settings",MODE_PRIVATE).edit().putString("folder",folder.name()).apply();
                    update();
                }
                d.dismiss();
            }).setNegativeButton(R.string.cancel,null).show();
    }
    private void requestStart(boolean manual){
        if(setupBusy())return;
        pendingFolder=folder;
        pendingMic=RecordingRules.microphoneForStart(manual,microphone.isChecked());
        // Every new session consumes its own one-shot checkbox, even if consent is cancelled.
        microphone.setChecked(false);
        advanceStart();
    }
    private void clearPending(){pendingMic=false;pendingFolder=folder;waitingConsent=false;waitingPermission=false;}
    private void advanceStart(){
        if(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            waitingPermission=true;requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFY);return;
        }
        if(!RecorderService.canNotify(this)){
            clearPending();
            new AlertDialog.Builder(this).setMessage(R.string.notification_blocked)
                .setPositiveButton(R.string.settings_notifications,(d,w)->notificationSettings())
                .setNegativeButton(R.string.cancel,null).show();return;
        }
        if(pendingMic&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            waitingPermission=true;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC_PERMISSION);return;
        }
        try{
            MediaProjectionManager mgr=getSystemService(MediaProjectionManager.class);
            Intent prompt=Build.VERSION.SDK_INT>=34?mgr.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()):mgr.createScreenCaptureIntent();
            waitingConsent=true;startActivityForResult(prompt,CAPTURE);
        }catch(Exception e){clearPending();toast(R.string.capture_failed);}
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==NOTIFY||request==MIC_PERMISSION){
            waitingPermission=false;
            if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)advanceStart();
            else{clearPending();toast(request==MIC_PERMISSION?R.string.mic_permission_denied:R.string.permission_needed);}
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=CAPTURE||!waitingConsent)return;
        boolean withMic=pendingMic;RecordingRules.Folder target=pendingFolder;
        clearPending();
        if(result!=RESULT_OK||data==null){toast(R.string.capture_cancelled);return;}
        if(RecorderService.phase()!=RecordingRules.Phase.IDLE||!RecorderService.canNotify(this))return;
        if(!RecordingRules.canStartWithMicrophone(withMic,
            checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)){
            toast(R.string.mic_permission_denied);return;
        }
        Rect bounds=getWindowManager().getMaximumWindowMetrics().getBounds();
        approvedStart=new Intent(this,RecorderService.class).setAction(RecorderService.START)
            .putExtra(RecorderService.DATA,data).putExtra(RecorderService.WIDTH,bounds.width())
            .putExtra(RecorderService.HEIGHT,bounds.height()).putExtra(RecorderService.DENSITY,getResources().getDisplayMetrics().densityDpi)
            .putExtra(RecorderService.MIC,withMic).putExtra(RecorderService.FOLDER,target.name());
        launching=true;
        // Start foreground microphone access only when the consent-granting activity is resumed.
        ui.post(this::launchApproved);
    }
    private void launchApproved(){
        if(!resumed||approvedStart==null)return;
        Intent i=approvedStart;approvedStart=null;
        try{
            if(RecorderService.phase()!=RecordingRules.Phase.IDLE||!RecorderService.canNotify(this)){
                launching=false;update();return;
            }
            startForegroundService(i);
            ui.postDelayed(()->{launching=false;if(RecorderService.phase()!=RecordingRules.Phase.IDLE)moveTaskToBack(true);else update();},600);
        }catch(Exception e){launching=false;toast(R.string.service_failed);update();}
    }
    private void addTile(){
        try{
            getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,RecorderTile.class),
                getString(R.string.tile_name),Icon.createWithResource(this,R.drawable.ic_screen),getMainExecutor(),
                result->toast(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED||
                    result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED?R.string.tile_added:R.string.tile_not_added));
        }catch(Exception e){toast(R.string.tile_not_added);}
    }
    private void notificationSettings(){
        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
    }
    private void language(){
        if(setupBusy()){toast(R.string.language_busy);return;}
        new AlertDialog.Builder(this).setTitle(R.string.language).setItems(new String[]{"English","Norsk bokmål"},
            (d,n)->getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(n==0?"en":"nb"))).show();
    }
    private void useVideo(boolean send){
        Uri uri=SavedVideo.uri(this);if(uri==null)return;
        try{startActivity(send?Intent.createChooser(SavedVideo.share(uri),getString(R.string.share_title)):SavedVideo.view(uri));}
        catch(Exception e){toast(R.string.open_failed);}
    }
    private void toast(int message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void update(){
        RecordingRules.Phase p=RecorderService.phase();
        boolean idle=!setupBusy();
        folderButton.setEnabled(idle);folderButton.setText(getString(R.string.folder,folder.path));
        microphone.setEnabled(idle);
        toggle.setEnabled(idle||p==RecordingRules.Phase.STARTING||p==RecordingRules.Phase.RECORDING);
        toggle.setText(idle?R.string.start:R.string.stop);
        paint(toggle,idle?GREEN:p==RecordingRules.Phase.STOPPING?GRAY:RED);
        toggle.setCompoundDrawablesWithIntrinsicBounds(idle?R.drawable.ic_screen:R.drawable.ic_record,0,0,0);
        status.setTextColor(idle?0xff86efac:0xfffca5a5);
        if(idle){
            int result=RecorderService.lastResult;
            if(result==R.string.saved_status)status.setText(getString(result,SavedVideo.name(this)));
            else if(result!=0){status.setText(result);status.setTextColor(0xfffca5a5);}
            else status.setText(R.string.idle);
        }else if(p==RecordingRules.Phase.RECORDING){
            long sec=Math.max(0,(SystemClock.elapsedRealtime()-RecorderService.startedElapsed)/1000);
            status.setText(getString(RecorderService.hasMicrophone()?R.string.recording_mic:R.string.recording,String.format(Locale.ROOT,"%02d:%02d",sec/60,sec%60)));
        }else status.setText(p==RecordingRules.Phase.STOPPING?R.string.stopping:R.string.starting);
        String name=SavedVideo.name(this);last.setText(name.isEmpty()?getString(R.string.no_last):name);
        open.setEnabled(!name.isEmpty()&&idle);share.setEnabled(!name.isEmpty()&&idle);
    }
    private final Runnable tick=new Runnable(){public void run(){update();ui.postDelayed(this,400);}};
    @Override protected void onResume(){super.onResume();resumed=true;ui.post(this::launchApproved);ui.removeCallbacks(tick);ui.post(tick);}
    @Override protected void onPause(){resumed=false;ui.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){ui.removeCallbacksAndMessages(null);super.onDestroy();}
}
