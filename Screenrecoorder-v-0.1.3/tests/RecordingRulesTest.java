package org.archruud.screenrecords;
import java.time.LocalDateTime;
public class RecordingRulesTest {
    static int count;
    static void check(boolean b){count++;if(!b)throw new AssertionError("Check "+count);}
    public static void main(String[] args){
        // Stable destination keys, only known shared folders, and strict session-only mic opt-in.
        check(RecordingRules.Folder.fromKey(null)==RecordingRules.Folder.CAMERA);
        check(RecordingRules.Folder.fromKey("../private")==RecordingRules.Folder.CAMERA);
        check(RecordingRules.Folder.fromKey("CAMERA").path.equals("DCIM/Camera/"));
        check(RecordingRules.Folder.fromKey("GALLERY").path.equals("DCIM/Screen Records/"));
        check(RecordingRules.Folder.fromKey("MOVIES").path.equals("Movies/Screen Records/"));
        check(RecordingRules.Folder.fromKey("DOWNLOADS").path.equals("Download/Screen Records/"));
        for(var folder:RecordingRules.Folder.values()){
            check(RecordingRules.Folder.fromKey(folder.name())==folder);
            check(folder.downloads==(folder==RecordingRules.Folder.DOWNLOADS));
        }
        check(!RecordingRules.microphoneForStart(false,false));
        check(!RecordingRules.microphoneForStart(false,true)); // tile ignores a checked app UI
        check(!RecordingRules.microphoneForStart(true,false));
        check(RecordingRules.microphoneForStart(true,true));
        check(!RecordingRules.canStartWithMicrophone(true,false));
        check(RecordingRules.canStartWithMicrophone(true,true));
        check(RecordingRules.canStartWithMicrophone(false,false));
        check(RecordingRules.canStartWithMicrophone(false,true));
        RecordingRules.Gate g=new RecordingRules.Gate();
        check(g.phase()==RecordingRules.Phase.IDLE);
        check(!g.begin(null));check(!g.begin(""));
        check(g.begin("one"));check(!g.begin("two"));
        check(!g.stop("two"));check(!g.started("two"));check(g.started("one"));
        check(g.phase()==RecordingRules.Phase.RECORDING);
        check(!g.started("one"));check(g.stop("one"));check(!g.stop("one"));
        check(!g.complete("two"));check(g.complete("one"));
        check(g.begin("two"));check(!g.stop("one"));check(!g.complete("one"));
        check(g.stop("two"));check(!g.started("two"));check(g.complete("two"));
        check(g.phase()==RecordingRules.Phase.IDLE);
        check(RecordingRules.filename(LocalDateTime.of(2026,12,21,8,4,7)).equals("screenrecords_2026-12-21_08-04-07.mp4"));
        for(int[] wh:new int[][]{{1080,2424},{2152,2076},{2424,1080},{720,1280},{1,1}}){
            var s=RecordingRules.size(wh[0],wh[1]);
            check(s.width()%2==0&&s.height()%2==0);
            check(Math.min(s.width(),s.height())<=1080&&Math.max(s.width(),s.height())<=1920);
            check(RecordingRules.bitrate(s)>=2_000_000&&RecordingRules.bitrate(s)<=6_000_000);
        }
        try{RecordingRules.size(0,10);throw new AssertionError("Invalid size accepted");}catch(IllegalArgumentException expected){count++;}
        System.out.println("PASS: "+count+" recording policy checks");
    }
}
