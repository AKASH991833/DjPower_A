package com.djpower.a;

import android.app.*;
import android.content.*;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import java.io.File;

public class PlaybackService extends Service {
    public static final String PLAY="djpower.play",TOGGLE="djpower.toggle",STOP="djpower.stop";
    private static final String CHANNEL="djpower_playback";
    private MediaPlayer player;
    private String title="DjPower_A Music";
    @Override public void onCreate(){super.onCreate();NotificationChannel ch=new NotificationChannel(CHANNEL,"Media playback",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(ch);}
    @Override public int onStartCommand(Intent i,int flags,int startId){if(i==null)return START_NOT_STICKY;String action=i.getAction();
        if(STOP.equals(action)){stopAll();return START_NOT_STICKY;}
        if(TOGGLE.equals(action)){if(player!=null){if(player.isPlaying())player.pause();else player.start();notifyPlayback();}return START_STICKY;}
        if(PLAY.equals(action)){String path=i.getStringExtra("path");if(path==null)return START_NOT_STICKY;
            File file=new File(path);File base=new File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS),"DjPower_A");
            try{if(!file.getCanonicalPath().startsWith(base.getCanonicalPath()+File.separator))return START_NOT_STICKY;
                if(player!=null){player.release();player=null;}
                title=file.getName();player=new MediaPlayer();player.setDataSource(path);player.prepare();player.setOnCompletionListener(p->stopAll());
                startForeground(7,notification());player.start();
            }catch(Exception e){stopAll();}
        }return START_STICKY;
    }
    private Notification notification(){Intent open=new Intent(this,MainActivity.class);PendingIntent content=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Intent toggle=new Intent(this,PlaybackService.class);toggle.setAction(TOGGLE);
        Intent stop=new Intent(this,PlaybackService.class);stop.setAction(STOP);
        return new Notification.Builder(this,CHANNEL).setContentTitle(title).setContentText(player!=null&&player.isPlaying()?"Playing in background":"Paused")
            .setSmallIcon(android.R.drawable.ic_media_play).setContentIntent(content)
            .addAction(android.R.drawable.ic_media_pause,"Play / Pause",PendingIntent.getService(this,1,toggle,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",PendingIntent.getService(this,2,stop,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT))
            .setOngoing(player!=null&&player.isPlaying()).build();}
    private void notifyPlayback(){getSystemService(NotificationManager.class).notify(7,notification());}
    private void stopAll(){if(player!=null){player.release();player=null;}stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    @Override public void onDestroy(){if(player!=null){player.release();player=null;}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
