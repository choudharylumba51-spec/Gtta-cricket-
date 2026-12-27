package com.kmcricket.controller;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class FloatingScoreService extends Service {
 private WindowManager wm;
 private View root;
 private WebView app;
 private String api,room,token;

 @Override public void onCreate(){super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);}

 @Override public int onStartCommand(Intent in,int flags,int id){
  if(in==null){stopSelf();return START_NOT_STICKY;}
  api=in.getStringExtra("api");room=in.getStringExtra("room");token=in.getStringExtra("token");
  if(api==null||room==null||token==null){stopSelf();return START_NOT_STICKY;}
  if(Build.VERSION.SDK_INT>=23&&!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
  if(Build.VERSION.SDK_INT>=26){
   NotificationChannel ch=new NotificationChannel("km_float","KM Cricket Floating App",NotificationManager.IMPORTANCE_LOW);
   ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
   Notification n=new Notification.Builder(this,"km_float").setContentTitle("KM Cricket Floating App").setContentText("Full controller is open in the top half").setSmallIcon(android.R.drawable.ic_menu_edit).setOngoing(true).build();
   if(Build.VERSION.SDK_INT>=34)startForeground(7416,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(7416,n);
  }
  showApp();return START_NOT_STICKY;
 }

 private GradientDrawable shape(int color,int stroke){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(14);d.setStroke(2,stroke);return d;
 }
 private TextView text(String value,int size){
  TextView t=new TextView(this);t.setText(value);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setGravity(Gravity.CENTER);return t;
 }

 private void showApp(){
  if(root!=null)return;
  android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
  int width=dm.widthPixels;
  int height=(int)(dm.heightPixels*0.52f);

  LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
  panel.setBackground(shape(0xff07111f,0xff42d6ad));
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(8,0,8,0);
  TextView grip=text("☰  KM CRICKET — FULL APP",14);bar.addView(grip,new LinearLayout.LayoutParams(0,38,1));
  TextView close=text("✕",20);close.setBackground(shape(0xff8b2938,0xffffaaaa));bar.addView(close,new LinearLayout.LayoutParams(42,34));
  panel.addView(bar,new LinearLayout.LayoutParams(-1,40));

  app=new WebView(this);
  WebSettings settings=app.getSettings();
  settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(true);settings.setAllowContentAccess(true);
  settings.setSupportZoom(false);settings.setLoadWithOverviewMode(true);
  app.setBackgroundColor(0xff07111f);
  app.addJavascriptInterface(new FloatingBridge(),"AndroidAuto");
  app.setWebViewClient(new WebViewClient());
  app.setWebChromeClient(new WebChromeClient());
  panel.addView(app,new LinearLayout.LayoutParams(-1,0,1));
  app.loadUrl("file:///android_asset/index.html");

  root=panel;
  int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
  int flags=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,type,flags,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;p.y=0;
  try{wm.addView(root,p);}catch(Exception e){root=null;stopSelf();return;}

  grip.setOnTouchListener(new View.OnTouchListener(){
   int startY,windowY;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==MotionEvent.ACTION_DOWN){startY=(int)e.getRawY();windowY=p.y;return true;}
    if(e.getAction()==MotionEvent.ACTION_MOVE){p.y=Math.max(0,Math.min(dm.heightPixels-height,windowY+(int)e.getRawY()-startY));wm.updateViewLayout(root,p);return true;}
    return e.getAction()==MotionEvent.ACTION_UP;
   }
  });
  close.setOnClickListener(v->stopSelf());
 }

 private class FloatingBridge {
  @JavascriptInterface public void startOverlay(String a,String r,String t){
   new Handler(Looper.getMainLooper()).post(()->Toast.makeText(FloatingScoreService.this,"पूरा KM Cricket ऐप पहले से floating window में खुला है।",Toast.LENGTH_SHORT).show());
  }
  @JavascriptInterface public void stopOverlay(){new Handler(Looper.getMainLooper()).post(()->stopSelf());}
 }

 @Override public void onDestroy(){
  if(app!=null){app.stopLoading();app.removeJavascriptInterface("AndroidAuto");app.destroy();app=null;}
  if(root!=null){try{wm.removeView(root);}catch(Exception ignored){}root=null;}
  super.onDestroy();
 }
 @Override public android.os.IBinder onBind(Intent i){return null;}
}