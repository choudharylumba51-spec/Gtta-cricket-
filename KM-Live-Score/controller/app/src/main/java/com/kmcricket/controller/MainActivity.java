package com.kmcricket.controller;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.os.Build;
import android.os.Bundle;
import android.webkit.*;
import android.widget.Toast;

public class MainActivity extends Activity {
 private static final int FILE_CHOOSER_REQUEST=7412, OVERLAY_REQUEST=7415;
 private ValueCallback<Uri[]> filePathCallback;
 private WebView web;
 private String overlayApi,overlayRoom,overlayToken;
 private boolean overlayPending=false;

 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  web=new WebView(this);
  WebSettings settings=web.getSettings();
  settings.setJavaScriptEnabled(true);
  settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(true);
  settings.setAllowContentAccess(true);
  web.addJavascriptInterface(new Bridge(),"AndroidAuto");
  web.setWebViewClient(new WebViewClient());
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
    if(filePathCallback!=null)filePathCallback.onReceiveValue(null);
    filePathCallback=callback;
    try{startActivityForResult(params.createIntent(),FILE_CHOOSER_REQUEST);}
    catch(Exception e){filePathCallback=null;return false;}
    return true;
   }
  });
  web.setBackgroundColor(0xff07111f);
  setContentView(web);
  web.loadUrl("file:///android_asset/index.html");
 }

 private class Bridge {
  @JavascriptInterface public void startOverlay(String api,String room,String token){
   runOnUiThread(()->{
    overlayApi=api;overlayRoom=room;overlayToken=token;
    if(Build.VERSION.SDK_INT>=23&&!Settings.canDrawOverlays(MainActivity.this)){
     overlayPending=true;
     Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));
     try{startActivityForResult(i,OVERLAY_REQUEST);}catch(Exception e){overlayPending=false;Toast.makeText(MainActivity.this,"Overlay permission screen नहीं खुली: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }else launchOverlay();
   });
  }
  @JavascriptInterface public void stopOverlay(){
   stopService(new Intent(MainActivity.this,FloatingScoreService.class));
  }
 }

 @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
  super.onActivityResult(requestCode,resultCode,data);
  if(requestCode==FILE_CHOOSER_REQUEST&&filePathCallback!=null){
   filePathCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode,data));
   filePathCallback=null;
  }
 }
 @Override protected void onResume(){
  super.onResume();
  if(overlayPending&&Build.VERSION.SDK_INT>=23&&Settings.canDrawOverlays(this)){
   overlayPending=false;launchOverlay();
  }
 }
 private void launchOverlay(){
  Intent i=new Intent(this,FloatingScoreService.class);
  i.putExtra("api",overlayApi);i.putExtra("room",overlayRoom);i.putExtra("token",overlayToken);
  try{
   if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);
   Toast.makeText(this,"Floating controller शुरू हो रहा है",Toast.LENGTH_SHORT).show();
   moveTaskToBack(true);
  }catch(Exception e){
   Toast.makeText(this,"Floating शुरू नहीं हुआ: "+e.getClass().getSimpleName()+" • "+e.getMessage(),Toast.LENGTH_LONG).show();
  }
 }
 @Override public void onBackPressed(){super.onBackPressed();}
}
