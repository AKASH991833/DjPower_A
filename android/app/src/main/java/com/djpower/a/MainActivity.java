package com.djpower.a;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.graphics.Color;
import android.view.View;
import android.widget.*;
import android.content.Context;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.mapper.VideoFormat;
import com.yausername.youtubedl_android.mapper.VideoInfo;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {
    private EditText url;
    private TextView status, details;
    private ProgressBar progress;
    private LinearLayout choices, library;
    private Spinner mode;
    private final List<VideoFormat> formats = new ArrayList<>();
    private VideoFormat chosen;
    private String activeUrl="";
    private volatile boolean initialized=false;
    private volatile boolean busy=false;
    private File folder;
    private static final String PROCESS="djpower-active";

    @Override public void onCreate(Bundle state){super.onCreate(state);
        folder=new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),"DjPower_A");folder.mkdirs();
        buildScreen();
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);}
        new Thread(()->{try{YoutubeDL.getInstance().init(getApplicationContext());FFmpeg.getInstance().init(getApplicationContext());initialized=true;msg("Engine ready. Paste a link.");}catch(Exception e){msg("Engine initialization failed: "+e.getMessage());}}).start();
        Intent i=getIntent();if(Intent.ACTION_SEND.equals(i.getAction())&&"text/plain".equals(i.getType())){String v=i.getStringExtra(Intent.EXTRA_TEXT);if(v!=null)url.setText(v);}
    }
    private void buildScreen(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xFF101128);
        LinearLayout root=UI.column(this);root.setPadding(UI.dp(this,18),UI.dp(this,26),UI.dp(this,18),UI.dp(this,35));scroll.addView(root);setContentView(scroll);
        TextView brand=UI.text(this,"◈ DjPower_A",25,Color.WHITE,true);root.addView(brand);
        TextView caption=UI.text(this,"LIQUID GLASS · MEDIA DOWNLOADER",10,UI.PURPLE,true);root.addView(caption,UI.margin(this,5));
        LinearLayout hero=UI.column(this);UI.pad(hero,this,20,23);hero.setBackground(UI.bg(0x504F4388,0x66B9A3FF,25,this));root.addView(hero,UI.margin(this,25));
        hero.addView(UI.text(this,"Your media.\nYour rules.",32,Color.WHITE,true));hero.addView(UI.text(this,"8K ready · Native downloads · Offline player",13,UI.MUTED,false),UI.margin(this,13));
        LinearLayout card=UI.column(this);UI.pad(card,this,17,20);card.setBackground(UI.bg(0x2DFFFFFF,0x33FFFFFF,23,this));root.addView(card,UI.margin(this,17));
        card.addView(UI.text(this,"PASTE YOUR LINK",12,UI.MUTED,true));
        url=new EditText(this);url.setTextColor(Color.WHITE);url.setHintTextColor(0xFFA8A6C1);url.setHint("https://youtube.com/watch?v=...");url.setInputType(17);url.setSingleLine();url.setBackground(UI.bg(0x30101026,0x50FFFFFF,13,this));UI.pad(url,this,12,13);card.addView(url,UI.margin(this,12));
        TextView scan=UI.button(this,"✧ Analyze available qualities");card.addView(scan,UI.margin(this,15));scan.setOnClickListener(v->analyze());
        details=UI.text(this,"Quality and file sizes appear here after analysis.",13,UI.MUTED,false);card.addView(details,UI.margin(this,16));
        mode=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Video (MP4)","Audio (MP3)","Full playlist · Video","Full playlist · MP3"});mode.setAdapter(adapter);card.addView(mode,UI.margin(this,12));
        choices=UI.column(this);card.addView(choices,UI.margin(this,10));
        TextView download=UI.button(this,"⬇ Download selected quality");card.addView(download,UI.margin(this,12));download.setOnClickListener(v->download());
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);card.addView(progress,UI.margin(this,16));
        status=UI.text(this,"Initializing download engine...",12,UI.MUTED,false);card.addView(status,UI.margin(this,9));
        TextView stop=UI.text(this,"Stop current download",13,UI.PURPLE,true);UI.pad(stop,this,12,16);card.addView(stop);stop.setOnClickListener(v->{try{YoutubeDL.getInstance().destroyProcessById(PROCESS);msg("Stop requested");}catch(Exception e){msg(e.getMessage());}});
        TextView libraryTitle=UI.text(this,"♫  My Media Library",21,Color.WHITE,true);root.addView(libraryTitle,UI.margin(this,27));
        TextView refresh=UI.button(this,"↻ Refresh local media");root.addView(refresh,UI.margin(this,9));refresh.setOnClickListener(v->refreshLibrary());
        library=UI.column(this);root.addView(library,UI.margin(this,10));refreshLibrary();
    }
    private void msg(String text){runOnUiThread(()->{status.setText(text);});}
    private boolean ready(){if(!initialized){msg("Engine still initializing or unavailable");return false;}if(busy){msg("Finish your current operation first");return false;}return true;}
    private String validUrl(){String s=url.getText().toString().trim();try{java.net.URI p=new java.net.URI(s);String h=p.getHost();if(!"https".equalsIgnoreCase(p.getScheme())||h==null||!(h.equals("youtube.com")||h.equals("www.youtube.com")||h.equals("m.youtube.com")||h.equals("music.youtube.com")||h.equals("youtu.be")))throw new Exception();return s;}catch(Exception e){msg("Paste a valid HTTPS YouTube URL");return null;}}
    private void analyze(){if(!ready())return;String s=validUrl();if(s==null)return;busy=true;msg("Retrieving quality and size information...");new Thread(()->{try{
            VideoInfo info=YoutubeDL.getInstance().getInfo(s);activeUrl=s;List<VideoFormat> list=info.getFormats();formats.clear();if(list!=null)for(VideoFormat f:list){if(f.getHeight()>0 && f.getVcodec()!=null && !"none".equals(f.getVcodec()) && f.getFormatId()!=null)formats.add(f);}
            formats.sort((a,b)->Integer.compare(b.getHeight(),a.getHeight()));
            runOnUiThread(()->{details.setText((info.getTitle()==null?"Media":info.getTitle())+"\n"+formats.size()+" video formats found");renderQualities();});msg("Select quality and download.");
        }catch(Exception e){msg("Analyze failed: "+e.getMessage());}finally{busy=false;}}).start();}
    private String size(long n){if(n<=0)return "Size unknown";if(n<1024*1024)return String.format(Locale.US,"%.1f KB",n/1024.0);if(n<1024L*1024*1024)return String.format(Locale.US,"%.1f MB",n/1048576.0);return String.format(Locale.US,"%.2f GB",n/1073741824.0);}
    private void renderQualities(){choices.removeAllViews();chosen=null;int count=0;for(VideoFormat f:formats){if(count++>=35)break;long n=f.getFileSize()>0?f.getFileSize():f.getFileSizeApproximate();TextView item=UI.text(this,f.getHeight()+"p  ·  "+f.getExt()+"  ·  "+f.getFps()+" FPS\n"+size(n)+(f.getFileSize()==0?" (estimated / video stream only)":" (video stream only)"),14,Color.WHITE,false);UI.pad(item,this,14,13);item.setBackground(UI.bg(0x2CFFFFFF,0x44FFFFFF,12,this));choices.addView(item,UI.margin(this,8));item.setOnClickListener(v->{chosen=f;for(int i=0;i<choices.getChildCount();i++)choices.getChildAt(i).setBackground(UI.bg(0x2CFFFFFF,0x44FFFFFF,12,this));item.setBackground(UI.bg(0x55B19BFF,0xFFB19BFF,12,this));});if(chosen==null){chosen=f;item.setBackground(UI.bg(0x55B19BFF,0xFFB19BFF,12,this));}}}
    private void download(){if(!ready())return;String s=validUrl();if(s==null)return;final int modeIndex=mode.getSelectedItemPosition();boolean audio=(modeIndex%2)==1;boolean playlist=modeIndex>=2;busy=true;progress.setProgress(0);msg("Starting download...");new Thread(()->{try{
        YoutubeDLRequest request=new YoutubeDLRequest(s);request.addOption("-o",new File(folder,"%(title).160B [%(id)s].%(ext)s").getAbsolutePath());request.addOption("--continue");request.addOption("--no-overwrites");if(playlist)request.addOption("--yes-playlist");else request.addOption("--no-playlist");
        if(audio){request.addOption("-x");request.addOption("--audio-format","mp3");request.addOption("--audio-quality","0");request.addOption("-f","bestaudio/best");}
        else {String fmt=chosen!=null && !playlist?chosen.getFormatId()+"+bestaudio/best":"bestvideo+bestaudio/best";request.addOption("-f",fmt);request.addOption("--merge-output-format","mp4");}
        YoutubeDL.getInstance().execute(request,(p,eta,line)->{runOnUiThread(()->{progress.setProgress(Math.round(p));status.setText(String.format(Locale.US,"%.1f%% · ETA %ds · %s",p,eta,line==null?"":line));});return kotlin.Unit.INSTANCE;},PROCESS);
        msg("Download completed. Open My Media Library.");runOnUiThread(this::refreshLibrary);
    }catch(Exception e){msg("Download failed: "+e.getMessage());}finally{busy=false;}}).start();}
    private void refreshLibrary(){library.removeAllViews();File[] fs=folder.listFiles();if(fs==null||fs.length==0){library.addView(UI.text(this,"Nothing downloaded yet.",13,UI.MUTED,false));return;}Arrays.sort(fs,(a,b)->Long.compare(b.lastModified(),a.lastModified()));int count=0;for(File f:fs){if(!f.isFile() || !(f.getName().matches("(?i).*\\.(mp3|m4a|opus|flac|wav|mp4|mkv|webm|mov)$")))continue;if(count++>200)break;TextView item=UI.text(this,(f.getName().matches("(?i).*\\.(mp3|m4a|opus|flac|wav)$")?"♫ ":"▶ ")+f.getName()+"\n"+size(f.length()),13,Color.WHITE,false);UI.pad(item,this,14,14);item.setBackground(UI.bg(0x2DFFFFFF,0x44FFFFFF,12,this));library.addView(item,UI.margin(this,9));item.setOnClickListener(v->{Intent i=new Intent(this,PlayerActivity.class);i.putExtra("path",f.getAbsolutePath());startActivity(i);});}}
}
