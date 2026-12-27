package com.kmcricket.controller;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.util.concurrent.*;
import java.util.regex.*;

public class ScoreCaptureService extends Service {
  private MediaProjection projection;
  private VirtualDisplay display;
  private ImageReader reader;
  private TextRecognizer recognizer;
  private Handler handler;
  private ExecutorService net = Executors.newSingleThreadExecutor();
  private String api, room, token;
  private int candidateRuns=-1, candidateWk=-1, candidateBalls=-1, stableCount=0;
  private int lastRuns=-1, lastWk=-1, lastBalls=-1;
  private boolean busy=false;

  @Override public void onCreate() {
    super.onCreate();
    handler=new Handler(Looper.getMainLooper());
    recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    if(Build.VERSION.SDK_INT>=26) {
      NotificationChannel ch=new NotificationChannel("km_capture","KM Score Detection",NotificationManager.IMPORTANCE_LOW);
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }
  }

  @Override public int onStartCommand(Intent in,int flags,int id) {
    if(in==null){stopSelf();return START_NOT_STICKY;}
    api=in.getStringExtra("api"); room=in.getStringExtra("room"); token=in.getStringExtra("token");
    int rc=in.getIntExtra("resultCode",0);
    Intent data=in.getParcelableExtra("data");
    Notification notification;
    if(Build.VERSION.SDK_INT>=26) notification=new Notification.Builder(this,"km_capture")
      .setContentTitle("KM Cricket Auto Detect").setContentText("Scorecard screen is being read")
      .setSmallIcon(android.R.drawable.ic_menu_view).build();
    else notification=new Notification.Builder(this).setContentTitle("KM Cricket Auto Detect")
      .setContentText("Scorecard screen is being read").setSmallIcon(android.R.drawable.ic_menu_view)
      .setPriority(Notification.PRIORITY_LOW).build();
    if(Build.VERSION.SDK_INT>=29) startForeground(7414,notification,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
    else startForeground(7414,notification);

    if(api==null||room==null||token==null||data==null){stopSelf();return START_NOT_STICKY;}
    MediaProjectionManager manager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
    projection=manager.getMediaProjection(rc,data);
    if(projection==null){stopSelf();return START_NOT_STICKY;}
    projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},handler);

    android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
    int w=dm.widthPixels,h=dm.heightPixels,d=dm.densityDpi;
    reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);
    display=projection.createVirtualDisplay("KMScoreOCR",w,h,d,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
    handler.postDelayed(scan,1400);
    return START_NOT_STICKY;
  }

  private final Runnable scan=new Runnable(){@Override public void run(){
    if(reader==null){return;}
    if(!busy){
      Image image=null;
      try{
        image=reader.acquireLatestImage();
        if(image!=null){
          busy=true;
          Image.Plane plane=image.getPlanes()[0];
          ByteBuffer buffer=plane.getBuffer();
          int pixelStride=plane.getPixelStride(), rowStride=plane.getRowStride();
          Bitmap padded=Bitmap.createBitmap(rowStride/pixelStride,image.getHeight(),Bitmap.Config.ARGB_8888);
          padded.copyPixelsFromBuffer(buffer);
          Bitmap frame=Bitmap.createBitmap(padded,0,0,image.getWidth(),image.getHeight());
          padded.recycle();
          image.close(); image=null;
          recognizer.process(InputImage.fromBitmap(frame,0))
            .addOnSuccessListener(result->{try{parseAndSend(result.getText());}finally{frame.recycle();busy=false;}})
            .addOnFailureListener(error->{frame.recycle();busy=false;});
        }
      }catch(Exception error){if(image!=null)image.close();busy=false;}
    }
    if(reader!=null)handler.postDelayed(this,1700);
  }};

  private void parseAndSend(String raw) {
    if(raw==null)return;
    String normalized=raw.replace('\u00a0',' ').toUpperCase();
    String[] lines=normalized.split("\\r?\\n");
    int runs=-1,wickets=-1;
    Pattern scorePattern=Pattern.compile("\\b(\\d{1,3})\\s*/\\s*(\\d{1,2})\\b");
    for(String line:lines){
      Matcher m=scorePattern.matcher(line);
      if(m.find()){
        int r=Integer.parseInt(m.group(1)),w=Integer.parseInt(m.group(2));
        if(r<=500&&w<=10){runs=r;wickets=w;break;}
      }
    }
    Matcher over=Pattern.compile("(?:OVERS?|OV)\\s*[:.]?\\s*(\\d{1,3})\\s*[.]\\s*([0-5])\\b").matcher(normalized);
    boolean overFound=over.find();
    if(!overFound){over=Pattern.compile("\\b(\\d{1,3})\\s*[.]\\s*([0-5])\\s*(?:OVERS?|OV)\\b").matcher(normalized);overFound=over.find();}
    if(runs<0||!overFound)return;
    final int parsedRuns=runs, parsedWickets=wickets;
    final int completedOvers=Integer.parseInt(over.group(1));
    final int ballsInOver=Integer.parseInt(over.group(2));
    if(completedOvers>150)return;
    int legalBalls=completedOvers*6+ballsInOver;
    if(parsedRuns==candidateRuns&&parsedWickets==candidateWk&&legalBalls==candidateBalls)stableCount++;
    else {candidateRuns=parsedRuns;candidateWk=parsedWickets;candidateBalls=legalBalls;stableCount=1;}
    // Require the same score and over in two consecutive OCR scans before changing the live match.
    if(stableCount<2)return;
    if(parsedRuns==lastRuns&&parsedWickets==lastWk&&legalBalls==lastBalls)return;
    lastRuns=parsedRuns;lastWk=parsedWickets;lastBalls=legalBalls;
    net.execute(()->updateState(parsedRuns,parsedWickets,completedOvers,ballsInOver,legalBalls));
  }

  private void updateState(int runs,int wickets,int completedOvers,int ballsInOver,int legalBalls) {
    HttpURLConnection c=null;
    try{
      URL getUrl=new URL(api+"/api/rooms/"+room);
      c=(HttpURLConnection)getUrl.openConnection(); c.setRequestMethod("GET"); c.setConnectTimeout(6000); c.setReadTimeout(6000);
      if(c.getResponseCode()!=200)return;
      JSONObject root=new JSONObject(read(c.getInputStream()));
      JSONObject state=root.getJSONObject("state");
      c.disconnect(); c=null;
      // Avoid applying an old scorecard frame over a newer controller update in the same innings.
      int oldRuns=state.optInt("runs",0), oldWickets=state.optInt("wickets",0);
      int oldBalls=state.optInt("balls",0);
      if(runs<oldRuns || wickets<oldWickets || legalBalls<oldBalls)return;
      state.put("runs",runs); state.put("wickets",wickets);
      state.put("overNumber",completedOvers+1); state.put("ballNumber",ballsInOver+1);
      state.put("balls",legalBalls); state.put("overStarted",true); state.put("ballStarted",false);
      state.put("lastEvent","AUTO DETECTED SCORECARD");
      state.put("commentary","Scorecard OCR: "+runs+"/"+wickets+" • "+completedOvers+"."+ballsInOver+" overs");
      c=(HttpURLConnection)new URL(api+"/api/rooms/"+room).openConnection();
      c.setRequestMethod("PUT"); c.setDoOutput(true); c.setConnectTimeout(6000); c.setReadTimeout(6000);
      c.setRequestProperty("Content-Type","application/json");
      c.setRequestProperty("X-Controller-Token",token);
      byte[] body=new JSONObject().put("state",state).toString().getBytes("UTF-8");
      c.getOutputStream().write(body);
      int status=c.getResponseCode();
      InputStream response=status>=200&&status<300?c.getInputStream():c.getErrorStream();
      if(response!=null)response.close();
    }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
  }

  private String read(InputStream in)throws Exception{
    ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] bytes=new byte[4096]; int n;
    while((n=in.read(bytes))>0)out.write(bytes,0,n);
    return out.toString("UTF-8");
  }

  @Override public void onDestroy(){
    if(handler!=null)handler.removeCallbacksAndMessages(null);
    if(display!=null)display.release();
    if(reader!=null)reader.close();
    if(projection!=null)projection.stop();
    if(recognizer!=null)recognizer.close();
    net.shutdownNow();
    super.onDestroy();
  }
  @Override public IBinder onBind(Intent intent){return null;}
}