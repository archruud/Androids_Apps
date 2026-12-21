package org.archruud.screenrecords;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.display.*;
import android.media.MediaRecorder;
import android.media.projection.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.Surface;
import java.time.LocalDateTime;
import java.util.UUID;

public final class RecorderService extends Service {
    static final String START="org.archruud.screenrecords.START", STOP="org.archruud.screenrecords.STOP";
    static final String DATA="consent", WIDTH="width", HEIGHT="height", DENSITY="density", TOKEN="token", MIC="microphone", FOLDER="folder";
    static final String CHANNEL="recording", RESULTS="results";
    private static final int NOTICE=10, RESULT=11;
    private static final RecordingRules.Gate gate=new RecordingRules.Gate();
    private static volatile RecorderService active;
    static volatile long startedElapsed;
    static volatile int lastResult;
    static RecordingRules.Phase phase(){return gate.phase();}
    static boolean hasMicrophone(){RecorderService a=active;return a!=null&&a.session!=null&&a.session.microphone;}
    private HandlerThread thread;
    private Handler worker;
    private final Handler main=new Handler(Looper.getMainLooper());
    private Session session;
    private boolean normalEnd;
    private volatile boolean destroyed;

    private static final class Session {
        final String id=UUID.randomUUID().toString();
        final boolean microphone;
        final RecordingRules.Folder folder;
        Session(boolean microphone,RecordingRules.Folder folder){this.microphone=microphone;this.folder=folder;}
        MediaProjection projection;
        MediaProjection.Callback callback;
        VirtualDisplay display;
        MediaRecorder recorder;
        Surface surface;
        ParcelFileDescriptor file;
        Uri uri;
        String name;
        boolean started, finished;
    }

    static void channels(Context c){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,c.getString(R.string.channel_record),NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(RESULTS,c.getString(R.string.channel_result),NotificationManager.IMPORTANCE_DEFAULT));
    }
    static boolean canNotify(Context c){
        channels(c);
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        return c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
            && nm.areNotificationsEnabled() && nm.getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    @Override public void onCreate(){
        super.onCreate();
        channels(this);
        thread=new HandlerThread("screen-recording");
        thread.start();worker=new Handler(thread.getLooper());
    }
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i!=null&&STOP.equals(i.getAction())){
            if(session!=null&&session.id.equals(i.getStringExtra(TOKEN)))requestStop();
            else if(session==null)stopSelf();
            return START_NOT_STICKY;
        }
        if(i==null||!START.equals(i.getAction())){
            if(session==null)stopSelf();
            return START_NOT_STICKY;
        }
        if(session!=null)return START_NOT_STICKY;
        Intent consent=i.getParcelableExtra(DATA,Intent.class);
        if(consent==null||!canNotify(this)){lastResult=R.string.capture_failed;stopSelf();return START_NOT_STICKY;}
        boolean microphone=i.getBooleanExtra(MIC,false);
        if(!RecordingRules.canStartWithMicrophone(microphone,
            checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)){
            lastResult=R.string.mic_permission_denied;stopSelf();return START_NOT_STICKY;
        }
        Session s=new Session(microphone,RecordingRules.Folder.fromKey(i.getStringExtra(FOLDER)));
        if(!gate.begin(s.id)){stopSelf();return START_NOT_STICKY;}
        session=s;active=this;lastResult=0;
        try{
            startForeground(NOTICE,notification(R.string.notification_starting,s,true),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION | (s.microphone?ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE:0));
        }catch(RuntimeException e){
            gate.complete(s.id);active=null;session=null;lastResult=R.string.service_failed;stopSelf();
            RecorderTile.refresh(this);return START_NOT_STICKY;
        }
        RecorderTile.refresh(this);
        int w=i.getIntExtra(WIDTH,0),h=i.getIntExtra(HEIGHT,0),density=i.getIntExtra(DENSITY,160);
        worker.post(()->prepare(s,consent,w,h,density));
        return START_NOT_STICKY;
    }
    private void prepare(Session s,Intent consent,int w,int h,int density){
        try{
            if(phase()!=RecordingRules.Phase.STARTING){finishSession(s,false);return;}
            s.projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,consent);
            if(s.projection==null)throw new IllegalStateException("No projection");
            s.callback=new MediaProjection.Callback(){
                @Override public void onStop(){gate.stop(s.id);finishSession(s,false);}
            };
            s.projection.registerCallback(s.callback,worker);
            RecordingRules.Size size=RecordingRules.size(w,h);
            s.name=RecordingRules.filename(LocalDateTime.now());
            ContentValues values=new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME,s.name);
            values.put(MediaStore.MediaColumns.MIME_TYPE,"video/mp4");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,s.folder.path);
            values.put(MediaStore.MediaColumns.IS_PENDING,1);
            Uri collection=s.folder.downloads?MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY):
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            s.uri=getContentResolver().insert(collection,values);
            if(s.uri==null)throw new IllegalStateException("No output");
            s.file=getContentResolver().openFileDescriptor(s.uri,"w");
            if(s.file==null)throw new IllegalStateException("No file descriptor");
            if(phase()!=RecordingRules.Phase.STARTING){finishSession(s,false);return;}
            s.recorder=new MediaRecorder(this);
            if(s.microphone)s.recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            s.recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            s.recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            s.recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            if(s.microphone){
                s.recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                s.recorder.setAudioChannels(1);
                s.recorder.setAudioSamplingRate(48000);
                s.recorder.setAudioEncodingBitRate(96000);
            }
            s.recorder.setVideoSize(size.width(),size.height());
            s.recorder.setVideoFrameRate(30);
            s.recorder.setVideoEncodingBitRate(RecordingRules.bitrate(size));
            s.recorder.setOutputFile(s.file.getFileDescriptor());
            s.recorder.setOnErrorListener((r,what,extra)->worker.post(()->{gate.stop(s.id);finishSession(s,true);}));
            s.recorder.prepare();
            s.surface=s.recorder.getSurface();
            s.display=s.projection.createVirtualDisplay("Screen Records",size.width(),size.height(),density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,s.surface,null,worker);
            if(s.display==null)throw new IllegalStateException("Display unavailable");
            if(phase()!=RecordingRules.Phase.STARTING){finishSession(s,false);return;}
            s.recorder.start();s.started=true;startedElapsed=SystemClock.elapsedRealtime();
            if(!gate.started(s.id)){finishSession(s,false);return;}
            main.post(()->{
                if(!destroyed&&gate.matches(s.id)&&phase()==RecordingRules.Phase.RECORDING){
                    getSystemService(NotificationManager.class).notify(NOTICE,notification(R.string.notification_recording,s,true));
                    RecorderTile.refresh(this);
                }
            });
        }catch(Exception e){android.util.Log.w("ScreenRecords","Unable to prepare recording",e);gate.stop(s.id);finishSession(s,true);}
    }
    static void stopFromUi(){
        RecorderService service=active;
        if(service!=null)service.main.post(service::requestStop);
    }
    private void requestStop(){
        Session s=session;
        if(s==null||!gate.stop(s.id))return;
        if(!destroyed)getSystemService(NotificationManager.class).notify(NOTICE,notification(R.string.notification_stopping,s,false));
        RecorderTile.refresh(this);
        worker.post(()->finishSession(s,false));
    }
    // Only the worker owns capture objects and the new output row.
    private void finishSession(Session s,boolean error){
        if(s.finished)return;
        s.finished=true;gate.stop(s.id);
        boolean saved=false;
        if(s.started&&s.recorder!=null){
            try{s.recorder.stop();saved=!error;}catch(RuntimeException e){android.util.Log.w("ScreenRecords","Unable to finalize video",e);}
        }
        if(s.display!=null)try{s.display.release();}catch(Exception ignored){}
        if(s.recorder!=null)try{s.recorder.release();}catch(Exception ignored){}
        if(s.surface!=null)try{s.surface.release();}catch(Exception ignored){}
        if(s.projection!=null){
            try{if(s.callback!=null)s.projection.unregisterCallback(s.callback);}catch(Exception ignored){}
            try{s.projection.stop();}catch(Exception ignored){}
        }
        if(s.file!=null)try{s.file.close();}catch(Exception e){saved=false;}
        if(saved&&s.uri!=null){
            // Validate nonempty output before exposing it to other apps.
            try(ParcelFileDescriptor check=getContentResolver().openFileDescriptor(s.uri,"r")){
                if(check==null||check.getStatSize()<=0)saved=false;
            }catch(Exception e){saved=false;}
            if(saved)try{
                ContentValues v=new ContentValues();v.put(MediaStore.MediaColumns.IS_PENDING,0);
                saved=getContentResolver().update(s.uri,v,null,null)>0;
            }catch(Exception e){saved=false;}
        }else saved=false;
        if(saved)SavedVideo.remember(this,s.uri,s.name);
        else if(s.uri!=null)try{getContentResolver().delete(s.uri,null,null);}catch(Exception ignored){}
        final boolean ok=saved;
        final int failure=error?R.string.failed_status:R.string.short_status;
        main.post(()->{
            if(!gate.complete(s.id))return;
            startedElapsed=0;lastResult=ok?R.string.saved_status:failure;
            if(active==this)active=null;
            RecorderTile.refresh(this);
            if(!destroyed){
                normalEnd=true;
                stopForeground(STOP_FOREGROUND_REMOVE);
                Notification result=new Notification.Builder(this,RESULTS)
                    .setSmallIcon(R.drawable.ic_screen)
                    .setContentTitle(getString(ok?R.string.notification_saved:R.string.notification_failed))
                    .setContentText(ok?getString(R.string.saved_status,s.name):getString(failure))
                    .setContentIntent(mainIntent()).setAutoCancel(true).build();
                try{getSystemService(NotificationManager.class).notify(RESULT,result);}catch(Exception ignored){}
                stopSelf();
            }
        });
    }
    private PendingIntent mainIntent(){
        return PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    private Notification notification(int title,Session s,boolean stoppable){
        Notification.Builder b=new Notification.Builder(this,CHANNEL)
            .setSmallIcon(R.drawable.ic_record).setContentTitle(getString(title))
            .setContentText(getString(s.microphone?R.string.notification_mic_body:R.string.notification_recording_body)).setContentIntent(mainIntent())
            .setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_SERVICE);
        if(title==R.string.notification_recording)b.setUsesChronometer(true).setWhen(System.currentTimeMillis());
        if(stoppable){
            Intent stop=new Intent(this,RecorderService.class).setAction(STOP).setData(Uri.parse("screenrecords:stop/"+s.id)).putExtra(TOKEN,s.id);
            PendingIntent action=PendingIntent.getService(this,2,stop,PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(null,getString(R.string.stop),action).build());
        }
        return b.build();
    }
    @Override public void onDestroy(){
        destroyed=true;
        Session s=session;
        if(!normalEnd&&s!=null){
            gate.stop(s.id);worker.post(()->finishSession(s,false));
        }
        thread.quitSafely();super.onDestroy();
    }
}
