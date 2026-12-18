package com.covenantdevs.witchwave;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.content.Intent;
import android.view.View;
import android.widget.*;
import android.webkit.*;
import java.util.Collections;

// Remote content never shares the local player's JavaScript interface.
public final class MusicActivity extends Activity {
 private WebView player;
 private String fallback;
 static boolean valid(String url){
  if(url==null||url.length()>3000)return false;
  return url.matches("https://music[.]youtube[.]com/(explore|library|search[?]q=[A-Za-z0-9%._!~*'()-]+|watch[?]v=[A-Za-z0-9_-]{11}|playlist[?]list=[A-Za-z0-9_-]{10,100})")
   ||url.matches("https://www[.]youtube[.]com/embed/([A-Za-z0-9_-]{11}([?]playlist=[A-Za-z0-9_-]{11}(,[A-Za-z0-9_-]{11}){0,48})?|videoseries[?]list=[A-Za-z0-9_-]{10,100})");
 }
 private void external(String link){
  Uri u=Uri.parse(link);
  if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1)return;
  if(!java.util.Arrays.asList("music.youtube.com","www.youtube.com","accounts.google.com","consent.youtube.com","support.google.com").contains(u.getHost()))return;
  try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){Toast.makeText(this,"No se pudo abrir el enlace.",Toast.LENGTH_SHORT).show();}
 }
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  String url=getIntent().getStringExtra("url");
  fallback=getIntent().getStringExtra("fallback");
  if(!valid(url)||!valid(fallback)){finish();return;}
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setBackgroundColor(0xff150e14);
  box.setOnApplyWindowInsetsListener((v,i)->{
   v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();
  });
  LinearLayout bar=new LinearLayout(this);
  Button back=new Button(this,null,android.R.attr.borderlessButtonStyle);back.setText("‹ WitchWave");back.setAllCaps(false);back.setTextColor(0xffff91a6);back.setOnClickListener(v->finish());
  Button open=new Button(this,null,android.R.attr.borderlessButtonStyle);open.setText("YouTube Music ↗");open.setAllCaps(false);
  open.setOnClickListener(v->{
   String current=player.getUrl();
   external(current!=null&&current.startsWith("https://music.youtube.com/")?current:fallback);
  });
  bar.addView(back);bar.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));bar.addView(open);
  box.addView(bar);
  player=new WebView(this);player.setBackgroundColor(0xff09090a);
  box.addView(player,new LinearLayout.LayoutParams(-1,0,1));setContentView(box);
  WebSettings settings=player.getSettings();
  settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
  settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  player.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
    Uri u=r.getUrl();
    if(!"https".equals(u.getScheme()))return true;
    if(!r.isForMainFrame())return false;
    if("music.youtube.com".equals(u.getHost())||("www.youtube.com".equals(u.getHost())&&u.getPath()!=null&&u.getPath().startsWith("/embed/")))return false;
    if("accounts.google.com".equals(u.getHost()))external("https://music.youtube.com/library");
    else external(u.toString());
    return true;
   }
   @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
    if(r.isForMainFrame())Toast.makeText(MusicActivity.this,"Revisá tu conexión o tocá YouTube Music ↗.",Toast.LENGTH_LONG).show();
   }
  });
  player.setWebChromeClient(new WebChromeClient());
  if(url.startsWith("https://www.youtube.com/embed/"))player.loadUrl(url,Collections.singletonMap("Referer","https://"+getPackageName()+"/"));
  else player.loadUrl(url);
 }
 @Override public void onBackPressed(){if(player!=null&&player.canGoBack())player.goBack();else finish();}
 @Override protected void onPause(){if(player!=null)player.onPause();super.onPause();}
 @Override protected void onResume(){super.onResume();if(player!=null)player.onResume();}
 @Override protected void onDestroy(){if(player!=null){player.stopLoading();player.destroy();}super.onDestroy();}
}
