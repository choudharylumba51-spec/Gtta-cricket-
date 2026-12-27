package com.kmcricket.controller;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import androidx.annotation.Nullable;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.util.concurrent.*;
import java.util.regex.*;

public class ScoreCaptureService extends Service {
 private MediaProjection projection; private VirtualDisplay display; private ImageReader reader; private TextRecognizer recognizer; private Handler handler; private ExecutorService net=Executors.newSingleThreadExecutor(); private String api,room,token; private long lastSend=0; private int lastRuns=-1,lastWk=-1,lastBalls=-1; private boolean busy=false;
 @Override public void onCreate(){super.onCreate();handler= new Handler(Looper.getMainLooper());recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);NotificationChannel ch=new NotificationChannel("km_capture","KM Score Detection",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);}
 @Override public int onStartCommand(Intent in,int flags,int id){api=in.getStringExtra("api");room=in.getStringExtra("room");token=in.getStringExtra("token");int rc=in.getIntExtra("resultCode",0);Intent data=in.getParcelableExtra("data");startForeground(7414,new Notification.Builder(this,"km_capture").setContentTitle("KM Cricket Auto Detect").setContentText("Scorecard screen is being read").setSmallIcon(android.R.drawable.ic_menu_view).build(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
  MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);projection=m.getMediaProjection(rc,data);if(projection==null){stopSelf();return START_NOT_STICKY;}projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},handler);
  android.util.DisplayMetrics dm=getResources().getDisplayMetrics();int w=dm.widthPixels,h=dm.heightPixels,d=dm.densityDpi;reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);display=projection.createVirtualDisplay("KMScoreOCR",w,h,d,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);handler.postDelayed(scan,1200);return START_STICKY;}
 private final Runnable scan=new Runnable(){public void run(){if(reader==null||busy)return;Image im=null;try{im=reader.acquireLatestImage();if(im!=null){busy=true;Image.Plane p=im.getPlanes()[0];ByteBuffer buf=p.getBuffer();int pix=p.getPixelStride(),row=p.getRowStride();Bitmap b=Bitmap.createBitmap(row/pix,im.getHeight(),Bitmap.Config.ARGB_8888);b.copyPixelsFromBuffer(buf);Bitmap crop=Bitmap.createBitmap(b,0,0,im.getWidth(),im.getHeight());recognizer.process(InputImage.fromBitmap(crop,0)).addOnSuccessListener(t->{parseAndSend(t.getText());busy=false;}).addOnFailureListener(e->{busy=false;});b.recycle();crop.recycle();}}catch(Exception e){busy=false;}finally{if(im!=null)im.close();}handler.postDelayed(this,1600);}};
 private void parseAndSend(String text){String s=text.replaceAll("\\s+"," ").toUpperCase();Matcher score=Pattern.compile("(?<!\\d)(\\d{1,3})\\s*[/ -]\\s*(10|[0-9])(?=\\D|$)").matcher(s);Matcher over=Pattern.compile("(\\d{1,3})\\s*[.]\\s*([0-6])").matcher(s);if(!score.find()||!over.find())return;int runs=Integer.parseInt(score.group(1)),wk=Integer.parseInt(score.group(2)),ov=Integer.parseInt(over.group(1)),ball=Integer.parseInt(over.group(2));if(wk>10||ball>6||runs>500||ov>150)return;int legal=ov*6+ball;if(runs==lastRuns&&wk==lastWk&&legal==lastBalls)return;if(System.currentTimeMillis()-lastSend<2500)return;lastRuns=runs;lastWk=wk;lastBalls=legal;lastSend=System.currentTimeMillis();net.execute(()->updateState(runs,wk,ov,ball,legal));}
 private void updateState(int runs,int wk,int ov,int ball,int legal){HttpURLConnection c=null;try{URL u=new URL(api+"/api/rooms/"+room);c=(HttpURLConnection)u.openConnection();c.setRequestMethod("GET");c.setConnectTimeout(5000);JSONObject root=new JSONObject(read(c.getInputStream()));JSONObject st=root.getJSONObject("state");c.disconnect();st.put("runs",runs);st.put("wickets",wk);st.put("overNumber",Math.max(1,ov+1));st.put("ballNumber",ball==6?1:ball+1);st.put("balls",legal);st.put("overStarted",true);st.put("ballStarted",false);st.put("lastEvent","AUTO DETECTED SCORECARD");st.put("commentary","Scorecard OCR update");c=(HttpURLConnection)new URL(api+"/api/rooms/"+room).openConnection();c.setRequestMethod("PUT");c.setDoOutput(true);c.setConnectTimeout(5000);c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("X-Controller-Token",token);byte[] body=new JSONObject().put("state",st).toString().getBytes("UTF-8");c.getOutputStream().write(body);c.getInputStream().close();}catch(Exception e){}finally{if(c!=null)c.disconnect();}}
 private String read(InputStream in)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] x=new byte[4096];int n;while((n=in.read(x))>0)b.write(x,0,n);return b.toString("UTF-8");}
 @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);if(display!=null)display.release();if(reader!=null)reader.close();if(projection!=null)projection.stop();if(recognizer!=null)recognizer.close();net.shutdownNow();super.onDestroy();}
 @Nullable @Override public IBinder onBind(Intent i){return null;}
}