package com.djpower.a;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.net.Uri;
import android.view.Gravity;
import android.widget.*;
import java.io.File;

public class PlayerActivity extends Activity {
    private VideoView video;
    @Override public void onCreate(Bundle b){super.onCreate(b);
        String path=getIntent().getStringExtra("path");if(path==null){finish();return;}
        File file=new File(path);File base=new File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS),"DjPower_A");
        try{if(!file.getCanonicalPath().startsWith(base.getCanonicalPath()+File.separator)){finish();return;}}catch(Exception e){finish();return;}
        LinearLayout root=UI.column(this);root.setPadding(UI.dp(this,18),UI.dp(this,26),UI.dp(this,18),UI.dp(this,18));root.setBackgroundColor(0xFF101128);setContentView(root);
        TextView title=UI.text(this,file.getName(),18,Color.WHITE,true);root.addView(title,UI.margin(this,8));
        boolean audio=file.getName().matches("(?i).*\\.(mp3|m4a|opus|flac|wav)$");
        if(!audio){video=new VideoView(this);root.addView(video,new LinearLayout.LayoutParams(-1,0,1f));video.setVideoPath(file.getAbsolutePath());MediaController c=new MediaController(this);c.setAnchorView(video);video.setMediaController(c);video.start();}
        else{TextView art=UI.text(this,"♫",110,UI.PURPLE,true);art.setGravity(Gravity.CENTER);root.addView(art,new LinearLayout.LayoutParams(-1,0,1));
            Intent i=new Intent(this,PlaybackService.class);i.setAction(PlaybackService.PLAY);i.putExtra("path",file.getAbsolutePath());startForegroundService(i);}
        LinearLayout controls=UI.row(this);root.addView(controls,UI.margin(this,15));
        TextView play=UI.button(this,audio?"⏯ Pause / Resume":"⏯ Play / Pause");controls.addView(play,new LinearLayout.LayoutParams(0,-2,1));
        play.setOnClickListener(v->{if(audio){Intent i=new Intent(this,PlaybackService.class);i.setAction(PlaybackService.TOGGLE);startService(i);}else if(video!=null){if(video.isPlaying())video.pause();else video.start();}});
        TextView close=UI.button(this,"✕ Close");LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.leftMargin=UI.dp(this,9);controls.addView(close,cp);close.setOnClickListener(v->finish());
        if(audio){TextView stop=UI.text(this,"■ Stop background music",14,UI.MUTED,false);UI.pad(stop,this,12,22);root.addView(stop);stop.setOnClickListener(v->{Intent i=new Intent(this,PlaybackService.class);i.setAction(PlaybackService.STOP);startService(i);});}
    }
    @Override protected void onPause(){super.onPause();if(video!=null&&video.isPlaying())video.pause();}
}
