package com.kmcricket.controller;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;

public class FloatingScoreService extends Service {
 private WindowManager wm; private View root; private String api,room,token; private TextView status; private boolean busy=false; private WebView browser; private EditText address;
 @Override public void onCreate(){super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);}
 @Override public int onStartCommand(Intent in,int flags,int id){
  if(in==null){stopSelf();return START_NOT_STICKY;}
  api=in.getStringExtra("api");room=in.getStringExtra("room");token=in.getStringExtra("token");
  if(api==null||room==null||token==null){stopSelf();return START_NOT_STICKY;}
  if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel("km_float","KM Floating Score",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);Notification notification=new Notification.Builder(this,"km_float").setContentTitle("KM Cricket Floating Controller").setContentText("Floating score buttons are active").setSmallIcon(android.R.drawable.ic_menu_edit).setOngoing(true).build();
   if(Build.VERSION.SDK_INT>=34){startForeground(7416,notification,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);}else{startForeground(7416,notification);}}
  showPanel();return START_NOT_STICKY;
 }
 private GradientDrawable bg(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(18);d.setStroke(2,stroke);return d;}
 private TextView label(String text,int size){TextView v=new TextView(this);v.setText(text);v.setTextColor(Color.WHITE);v.setTextSize(size);v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);v.setGravity(Gravity.CENTER);return v;}
 private void showPanel(){
  if(root!=null)return;
  android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
  int panelWidth=dm.widthPixels-(int)(20*dm.density);
  int panelHeight=(int)(dm.heightPixels*0.94f);
  LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(8,6,8,6);card.setBackground(bg(0xd9102030,0xff42d6ad));
  LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=label("🏏  KM CRICKET • FLOATING",17);head.addView(title,new LinearLayout.LayoutParams(0,48,1));
  TextView close=label("✕",22);close.setPadding(16,0,16,0);close.setBackground(bg(0xff7b2835,0xffffa0a0));head.addView(close,new LinearLayout.LayoutParams(-2,44));card.addView(head);
  status=label("READY • रन चुनें",14);status.setTextColor(0xffaee9dc);card.addView(status,new LinearLayout.LayoutParams(-1,42));
  addRow(card,new String[]{"🏏 0","1 रन","2 रन"},new int[]{0,1,2},false);
  addRow(card,new String[]{"3 रन","4 रन","6 रन"},new int[]{3,4,6},false);
  addRow(card,new String[]{"✖  WICKET"},new int[]{-1},true);
  View spacer=new View(this);card.addView(spacer,new LinearLayout.LayoutParams(-1,0,1));
  TextView hint=label("🌐 LIVE WEB SCORECARD • SCROLL / TOUCH",12);hint.setTextColor(0xffd1deea);card.addView(hint,new LinearLayout.LayoutParams(-1,28));
  LinearLayout browserBar=new LinearLayout(this);browserBar.setGravity(Gravity.CENTER_VERTICAL);browserBar.setPadding(2,3,2,3);
  TextView back=label("‹",22);browserBar.addView(back,new LinearLayout.LayoutParams(38,42));
  TextView forward=label("›",22);browserBar.addView(forward,new LinearLayout.LayoutParams(38,42));
  address=new EditText(this);address.setSingleLine(true);address.setTextSize(13);address.setTextColor(Color.WHITE);address.setHintTextColor(0xffb9c9d8);address.setHint("Search Google or enter URL");address.setPadding(8,2,8,2);address.setBackground(bg(0xff203b52,0xff54758d));browserBar.addView(address,new LinearLayout.LayoutParams(0,42,1));
  TextView go=label("GO",13);go.setBackground(bg(0xff16745f,0xff7de5c8));browserBar.addView(go,new LinearLayout.LayoutParams(48,42));
  TextView reload=label("⟳",20);browserBar.addView(reload,new LinearLayout.LayoutParams(38,42));card.addView(browserBar);
  browser=new WebView(this);WebSettings ws=browser.getSettings();ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(true);ws.setSupportZoom(true);ws.setBuiltInZoomControls(true);ws.setDisplayZoomControls(false);browser.setBackgroundColor(Color.WHITE);browser.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView v,String url){if(address!=null)address.setText(url);}});
  browser.setWebChromeClient(new WebChromeClient());browser.loadUrl("https://www.google.com");
  LinearLayout.LayoutParams webLp=new LinearLayout.LayoutParams(-1,0,1);webLp.topMargin=4;card.addView(browser,webLp);
  View.OnClickListener navigate=v->{String q=address.getText().toString().trim();if(q.isEmpty())return;if(!q.matches("(?i)^https?://.*")){if(q.matches("(?i)^[a-z0-9.-]+\\.[a-z]{2,}(/.*)?$"))q="https://"+q;else try{q="https://www.google.com/search?q="+java.net.URLEncoder.encode(q,"UTF-8");}catch(Exception ignored){}}browser.loadUrl(q);};
  go.setOnClickListener(navigate);address.setOnEditorActionListener((v,a,event)->{navigate.onClick(go);return true;});back.setOnClickListener(v->{if(browser.canGoBack())browser.goBack();});forward.setOnClickListener(v->{if(browser.canGoForward())browser.goForward();});reload.setOnClickListener(v->browser.reload());
  root=card;
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(panelWidth,panelHeight,Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;p.y=(int)(8*dm.density);
  try{wm.addView(root,p);}catch(Exception e){root=null;stopSelf();return;}
  head.setOnTouchListener(new View.OnTouchListener(){int sx,sy,wx,wy;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){sx=(int)e.getRawX();sy=(int)e.getRawY();wx=p.x;wy=p.y;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){p.x=wx+(int)e.getRawX()-sx;p.y=wy+(int)e.getRawY()-sy;wm.updateViewLayout(root,p);return true;}return e.getAction()==MotionEvent.ACTION_UP; }});
  close.setOnClickListener(v->stopSelf());
 }
 private void addRow(LinearLayout card,String[] labels,int[] values,boolean danger){
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);row.setPadding(0,6,0,6);
  for(int i=0;i<labels.length;i++){final int val=values[i];TextView b=label(labels[i],17);b.setPadding(8,0,8,0);b.setBackground(bg(danger?0xffa52d3c:0xff14516a,danger?0xffffb1b1:0xff68d8bd));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,60,1);lp.setMargins(4,0,4,0);row.addView(b,lp);b.setOnClickListener(v->record(val));}
  card.addView(row);
 }
 private void record(int value){
  if(busy)return;busy=true;status.setText("Saving...");
  new Thread(()->{String message="Saved";HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(api+"/api/rooms/"+room).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(7000);
    if(c.getResponseCode()!=200)throw new Exception("Room unavailable");
    JSONObject root=new JSONObject(read(c.getInputStream()));JSONObject s=root.getJSONObject("state");c.disconnect();c=null;
    int runs=s.optInt("runs",0),w=s.optInt("wickets",0),balls=s.optInt("balls",0),deliveries=s.optInt("deliveries",0);
    int batterRuns=s.optInt("batter1Runs",0),batterBalls=s.optInt("batter1Balls",0),bowlRuns=s.optInt("bowlerRuns",0),bowlWk=s.optInt("bowlerWickets",0),bowlBalls=s.optInt("bowlerBalls",0);
    boolean wicket=value<0;int add=wicket?0:value;
    s.put("runs",runs+add);s.put("wickets",Math.min(10,w+(wicket?1:0)));s.put("deliveries",deliveries+1);s.put("balls",balls+1);
    s.put("overNumber",(balls+1)/6+1);s.put("ballNumber",(balls+1)%6+1);s.put("overStarted",true);s.put("ballStarted",false);
    if(!wicket){s.put("batter1Runs",batterRuns+add);s.put("batter1Balls",batterBalls+1);}else{s.put("bowlerWickets",bowlWk+1);s.put("wickets",Math.min(10,w+1));}
    s.put("bowlerRuns",bowlRuns+add);s.put("bowlerBalls",bowlBalls+1);
    JSONArray h=s.optJSONArray("history");if(h==null)h=new JSONArray();h.put(wicket?"W":String.valueOf(add));s.put("history",h);
    String event=wicket?"WICKET":"FLOATING +"+add;s.put("lastEvent",event);s.put("ticker",event);s.put("commentary",wicket?"विकेट गिरा!":"फ्लोटिंग कंट्रोल से "+add+" रन जोड़े गए।");
    JSONObject body=new JSONObject().put("state",s);
    c=(HttpURLConnection)new URL(api+"/api/rooms/"+room).openConnection();c.setRequestMethod("PUT");c.setDoOutput(true);c.setConnectTimeout(7000);c.setReadTimeout(7000);c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("X-Controller-Token",token);c.getOutputStream().write(body.toString().getBytes("UTF-8"));int code=c.getResponseCode();if(code<200||code>=300)throw new Exception("Sync failed");
   }catch(Exception e){message="Failed • retry";}finally{if(c!=null)c.disconnect();}
   final String m=message;new Handler(Looper.getMainLooper()).post(()->{busy=false;if(status!=null)status.setText(m);});
  }).start();
 }
 private String read(InputStream in)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))>0)o.write(b,0,n);return o.toString("UTF-8");}
 @Override public void onDestroy(){if(root!=null){wm.removeView(root);root=null;}if(browser!=null){browser.stopLoading();browser.destroy();browser=null;}super.onDestroy();}
 @Override public android.os.IBinder onBind(Intent i){return null;}
}