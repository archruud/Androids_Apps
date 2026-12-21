package org.archruud.screenrecords;

import android.content.*;
import android.net.Uri;

final class SavedVideo {
    private static final String PREF="screenrecords_local";
    static void remember(Context c,Uri uri,String name){
        c.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit()
            .putString("last_uri",uri.toString()).putString("last_name",name).apply();
    }
    static Uri uri(Context c){
        String s=c.getSharedPreferences(PREF,Context.MODE_PRIVATE).getString("last_uri","");
        return s.isEmpty()?null:Uri.parse(s);
    }
    static String name(Context c){
        return c.getSharedPreferences(PREF,Context.MODE_PRIVATE).getString("last_name","");
    }
    static Intent view(Uri uri){
        return new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"video/mp4")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }
    static Intent share(Uri uri){
        Intent share=new Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM,uri);
        share.setClipData(ClipData.newRawUri("Screen recording",uri));
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return share;
    }
}
