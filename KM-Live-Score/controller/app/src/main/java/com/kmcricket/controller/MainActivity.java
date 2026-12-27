package com.kmcricket.controller;
import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.provider.Settings;
import android.os.Bundle;
import android.os.Build;
import android.webkit.*;
import android.widget.Toast;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

public class MainActivity extends Activity {
 private static final int FILE_CHOOSER_REQUEST=7412, CAPTURE_REQUEST=7413;
 private ValueCallback<Uri[]> filePathCallback; private WebView web;
 private String overlayApi,overlayRoom,overlayToken; private boolean overlayPending=false; private TextToSpeech tts; private boolean ttsReady=false;
 @Override public void onCreate(Bundle b){super.onCreate(b);tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS){int result=tts.setLanguage(new Locale("hi","IN"));ttsReady=result!=TextToSpeech.LANG_MISSING_DATA&&result!=TextToSpeech.LANG_NOT_SUPPORTED;}});web=new WebView(this);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(true);s.setAllowContentAccess(true);web.addJavascriptInterface(new Bridge(),"AndroidAuto");web.setWebViewClient(new WebViewClient());web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(filePathCallback!=null)filePathCallback.onReceiveValue(null);filePathCallback=cb;try{startActivityForResult(p.createIntent(),FILE_CHOOSER_REQUEST);}catch(Exception e){filePathCallback=null;return false;}return true;}});web.setBackgroundColor(0xff07111f);setContentView(web);web.loadUrl("file:///android_asset/index.html");}
 private class Bridge {
  @JavascriptInterface public void startCapture(String api,String room,String token){runOnUiThread(()->{Intent i=((MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE)).createScreenCaptureIntent();pendingApi=api;pendingRoom=room;pendingToken=token;startActivityForResult(i,CAPTURE_REQUEST);});}
  @JavascriptInterface public void stopCapture(){stopService(new Intent(MainActivity.this,ScoreCaptureService.class));}
  @JavascriptInterface public void startOverlay(String api,String room,String token){runOnUiThread(()->{overlayApi=api;overlayRoom=room;overlayToken=token;if(Build.VERSION.SDK_INT>=23&&!Settings.canDrawOverlays(MainActivity.this)){overlayPending=true;Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));startActivityForResult(i,7415);}else{launchOverlay();}});}
  @JavascriptInterface public void stopOverlay(){stopService(new Intent(MainActivity.this,FloatingScoreService.class));}
  @JavascriptInterface public void speakText(String text){runOnUiThread(()->{if(tts!=null&&ttsReady){tts.stop();tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"km-commentary");}else toastJs("Hindi Text-to-Speech voice इस फोन में उपलब्ध नहीं है।");});}
  @JavascriptInterface public void openGoogleSearch(String query){runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(query+" live cricket scorecard")));startActivity(i);}catch(Exception e){toastJs("Google search नहीं खुला।");}});}
  @JavascriptInterface public void fetchScorecardUrl(String address){new Thread(()->{org.json.JSONObject out=new org.json.JSONObject();try{java.net.URL u=new java.net.URL(address);java.net.HttpURLConnection c=(java.net.HttpURLConnection)u.openConnection();c.setConnectTimeout(9000);c.setReadTimeout(9000);c.setRequestProperty("User-Agent","Mozilla/5.0 KM-Cricket-Scorecard");java.io.InputStream in=c.getInputStream();java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0&&b.size()<500000)b.write(buf,0,n);c.disconnect();String page=b.toString("UTF-8").replaceAll("(?is)<script[^>]*>.*?</script>|<style[^>]*>.*?</style>"," ").replaceAll("(?s)<[^>]+>"," ").replace("&nbsp;"," ").replace("&amp;","&");page=page.replaceAll("\\s+"," ");if(page.length()>45000)page=page.substring(0,45000);out.put("text",page);}catch(Exception e){try{out.put("error","Link नहीं खुला: "+e.getMessage());}catch(Exception ignored){}}final String result=out.toString();runOnUiThread(()->{if(web!=null)web.evaluateJavascript("applyScorecardLinkResult("+result+")",null);});}).start();}
 }
 private String pendingApi,pendingRoom,pendingToken;
 @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode==FILE_CHOOSER_REQUEST&&filePathCallback!=null){filePathCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode,data));filePathCallback=null;}else if(requestCode==CAPTURE_REQUEST){if(resultCode==RESULT_OK&&data!=null){Intent svc=new Intent(this,ScoreCaptureService.class);svc.putExtra("resultCode",resultCode);svc.putExtra("data",data);svc.putExtra("api",pendingApi);svc.putExtra("room",pendingRoom);svc.putExtra("token",pendingToken);if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(svc);else startService(svc);toastJs("स्क्रीन पढ़ना शुरू हुआ। Scorecard को foreground में खोलें।");}else toastJs("Screen capture permission नहीं मिली।");}}
 private void toastJs(String msg){if(web!=null)web.evaluateJavascript("if(window.autoDetectStatus)autoDetectStatus("+org.json.JSONObject.quote(msg)+")",null);}
 @Override protected void onResume(){super.onResume();if(overlayPending&&Build.VERSION.SDK_INT>=23&&Settings.canDrawOverlays(this)){overlayPending=false;launchOverlay();}}
 private void launchOverlay(){Intent i=new Intent(this,FloatingScoreService.class);i.putExtra("api",overlayApi);i.putExtra("room",overlayRoom);i.putExtra("token",overlayToken);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);toastJs("Floating controller चालू हो गया।");}
 @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
 @Override public void onBackPressed(){super.onBackPressed();}
}