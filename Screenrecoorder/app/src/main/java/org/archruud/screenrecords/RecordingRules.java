package org.archruud.screenrecords;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Pure session gate: one user-approved session at a time, no stale stop actions. */
final class RecordingRules {
    enum Phase { IDLE, STARTING, RECORDING, STOPPING }
    enum Folder {
        CAMERA("DCIM/Camera/",false),
        GALLERY("DCIM/Screen Records/",false),
        MOVIES("Movies/Screen Records/",false),
        DOWNLOADS("Download/Screen Records/",true);
        final String path;
        final boolean downloads;
        Folder(String path,boolean downloads){this.path=path;this.downloads=downloads;}
        static Folder fromKey(String key){
            for(Folder f:values())if(f.name().equals(key))return f;
            return CAMERA;
        }
    }
    // A tile start never uses microphone, and a granted permission is not an opt-in.
    static boolean microphoneForStart(boolean manualStart,boolean checked){return manualStart&&checked;}
    static boolean canStartWithMicrophone(boolean requested,boolean permission){return !requested||permission;}
    record Size(int width,int height) {}
    static final class Gate {
        private Phase phase=Phase.IDLE;
        private String token;
        synchronized Phase phase(){return phase;}
        synchronized String token(){return token;}
        synchronized boolean begin(String id){
            if(id==null||id.isBlank()||phase!=Phase.IDLE)return false;
            token=id;phase=Phase.STARTING;return true;
        }
        synchronized boolean started(String id){
            if(!matches(id)||phase!=Phase.STARTING)return false;
            phase=Phase.RECORDING;return true;
        }
        synchronized boolean stop(String id){
            if(!matches(id)||(phase!=Phase.STARTING&&phase!=Phase.RECORDING))return false;
            phase=Phase.STOPPING;return true;
        }
        synchronized boolean complete(String id){
            if(!matches(id))return false;
            phase=Phase.IDLE;token=null;return true;
        }
        synchronized boolean matches(String id){return token!=null&&token.equals(id);}
    }
    static String filename(LocalDateTime t){
        return "screenrecords_"+t.format(DateTimeFormatter.ofPattern("uuuu-MM-dd_HH-mm-ss",Locale.ROOT))+".mp4";
    }
    static Size size(int width,int height){
        if(width<=0||height<=0)throw new IllegalArgumentException("Invalid display size");
        double scale=Math.min(1.0,Math.min(1080.0/Math.min(width,height),1920.0/Math.max(width,height)));
        // Even dimensions are required by common hardware AVC encoders.
        return new Size(Math.max(2,((int)(width*scale))/2*2),Math.max(2,((int)(height*scale))/2*2));
    }
    static int bitrate(Size s){
        // About 3–6 Mbit/s for a readable but reasonably small diagnostic clip.
        return (int)Math.max(2_000_000,Math.min(6_000_000,(long)s.width*s.height*3));
    }
}
