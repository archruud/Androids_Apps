package org.archruud.screenrecords;

import android.app.PendingIntent;
import android.content.*;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.*;

public final class RecorderTile extends TileService {
    static final String ACTION_TILE_START="org.archruud.screenrecords.TILE_START";
    static void refresh(Context c){
        try{requestListeningState(c,new ComponentName(c,RecorderTile.class));}catch(Exception ignored){}
    }
    @Override public void onTileAdded(){super.onTileAdded();update();}
    @Override public void onStartListening(){super.onStartListening();update();}
    private void update(){
        Tile t=getQsTile();if(t==null)return;
        RecordingRules.Phase p=RecorderService.phase();
        t.setLabel(getString(R.string.tile_name));
        t.setIcon(Icon.createWithResource(this,p==RecordingRules.Phase.RECORDING?R.drawable.ic_record:R.drawable.ic_screen));
        t.setState(p==RecordingRules.Phase.IDLE?Tile.STATE_INACTIVE:
            p==RecordingRules.Phase.STOPPING?Tile.STATE_UNAVAILABLE:Tile.STATE_ACTIVE);
        t.setSubtitle(getString(p==RecordingRules.Phase.RECORDING?R.string.tile_recording:
            p==RecordingRules.Phase.IDLE?R.string.tile_ready:R.string.tile_busy));
        t.updateTile();
    }
    @Override public void onClick(){
        super.onClick();
        RecordingRules.Phase p=RecorderService.phase();
        if(p==RecordingRules.Phase.RECORDING||p==RecordingRules.Phase.STARTING){RecorderService.stopFromUi();return;}
        if(p!=RecordingRules.Phase.IDLE)return;
        Runnable launch=()->{
            Intent i=new Intent(this,MainActivity.class).setAction(ACTION_TILE_START)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            if(Build.VERSION.SDK_INT>=34){
                startActivityAndCollapse(PendingIntent.getActivity(this,3,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
            }else startActivityAndCollapse(i);
        };
        if(isLocked())unlockAndRun(launch);else launch.run();
    }
}
