package com.covenantdevs.witchwave;
import android.accounts.*;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import android.view.View;
import java.io.*;
import java.util.ArrayList;
import org.json.JSONObject;

public final class MainActivity extends Activity {
 private WebView web;
 private boolean loaded;
 private String pendingShare;
 private void receive(Intent intent){
  if(!Intent.ACTION_SEND.equals(intent.getAction())||!"text/plain".equals(intent.getType()))return;
  String value=intent.getStringExtra(Intent.EXTRA_TEXT);
  if(value==null||value.length()>4096)return;
  if(loaded)result("receiveMusic",value);else pendingShare=value;
 }
 private ValueCallback<Uri[]> files;
 private static final String BASE="https://appassets.androidplatform.net/";
 private void result(String fn,String data){
  runOnUiThread(()->web.evaluateJavascript("window."+fn+"?.("+JSONObject.quote(data)+")",null));
 }
 private void launch(Uri u){
  if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1)return;
  String host=u.getHost();
  if(!java.util.Arrays.asList("accounts.spotify.com","open.spotify.com","music.youtube.com","www.youtube.com","support.google.com","developer.spotify.com","accounts.google.com").contains(host))return;
  runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){result("waveError","No hay una app para abrir este enlace.");}});
 }
 public final class Device {
  @JavascriptInterface public void music(String url,String fallback){
   if(!MusicActivity.valid(url)||!MusicActivity.valid(fallback)){result("waveError","Enlace musical inválido.");return;}
   runOnUiThread(()->startActivity(new Intent(MainActivity.this,MusicActivity.class).putExtra("url",url).putExtra("fallback",fallback)));
  }
  @JavascriptInterface public void visit(String url){launch(Uri.parse(url));}
  @JavascriptInterface public void google(){
   runOnUiThread(()->{
    try{startActivityForResult(AccountManager.newChooseAccountIntent(null,null,new String[]{"com.google"},null,null,null,null),8);}
    catch(Exception e){result("googleReady","");}
   });
  }
  @JavascriptInterface public void invite(String text){
   if(text.length()>1500)return;
   runOnUiThread(()->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Escuchar juntos")));
  }
 }
 @Override protected void onNewIntent(Intent i){
  super.onNewIntent(i);receive(i);
  Uri u=i.getData();
  if(u!=null&&"com.covenantdevs.witchwave.login".equals(u.getScheme())&&"callback".equals(u.getHost()))result("spotifyReady",u.toString());
 }
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  web=new WebView(this);web.setBackgroundColor(0xff100e11);
  web.setOnApplyWindowInsetsListener((v,insets)->{
   v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets.consumeSystemWindowInsets();
  });
  setContentView(web);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);
  s.setMediaPlaybackRequiresUserGesture(false);
  if(state==null)receive(getIntent());
  web.setWebViewClient(new WebViewClient(){
   @Override public void onPageFinished(WebView w,String url){
    if(!(BASE+"index.html").equals(url))return;
    loaded=true;
    if(pendingShare!=null){result("receiveMusic",pendingShare);pendingShare=null;}
   }
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){if(r.isForMainFrame())launch(r.getUrl());return true;}
   @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest req){
    Uri uri=req.getUrl();
    String url=uri.toString();
    if(url.startsWith(BASE)){
     String path=url.substring(BASE.length());
     if(path.matches("(media/)?[a-zA-Z0-9._-]+")){
      String type=path.endsWith(".css")?"text/css":path.endsWith(".html")?"text/html":path.endsWith(".jpg")?"image/jpeg":path.endsWith(".woff2")?"font/woff2":"application/javascript";
      try{return new WebResourceResponse(type,null,getAssets().open(path));}catch(Exception ignored){}
     }
    }
    if(!req.isForMainFrame()&&"https".equals(uri.getScheme())&&java.util.Arrays.asList("www.googleapis.com","api.spotify.com","accounts.spotify.com","i.ytimg.com","yt3.ggpht.com","yt3.googleusercontent.com","lh3.googleusercontent.com","i.scdn.co","image-cdn-ak.spotifycdn.com","mosaic.scdn.co").contains(uri.getHost()))return null;
    return new WebResourceResponse("text/plain","utf-8",null);
   }
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
    if(files!=null)files.onReceiveValue(null);files=cb;
    try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true),7);}
    catch(Exception e){cb.onReceiveValue(null);files=null;}return true;
   }
  });
  web.addJavascriptInterface(new Device(),"Wave");
  web.loadUrl(BASE+"index.html");
 }
 @Override public void onBackPressed(){web.evaluateJavascript("window.waveBack?.()||false",v->{if(!"true".equals(v))moveTaskToBack(true);});}
 @Override protected void onActivityResult(int code,int status,Intent data){
  super.onActivityResult(code,status,data);
  if(code==7&&files!=null){
   ArrayList<Uri> out=new ArrayList<>();
   if(status==RESULT_OK&&data!=null){
    if(data.getClipData()!=null){for(int j=0;j<data.getClipData().getItemCount();j++)out.add(data.getClipData().getItemAt(j).getUri());}
    else out.add(data.getData());
   }
   out.removeIf(u->u==null||!"content".equals(u.getScheme()));
   files.onReceiveValue(out.isEmpty()?null:out.toArray(new Uri[0]));files=null;
  }
  if(code==8){
   String name=status==RESULT_OK&&data!=null?data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME):null;
   if(name==null){result("googleReady","");return;}
   try{
    AccountManager.get(this).getAuthToken(new Account(name,"com.google"),"oauth2:https://www.googleapis.com/auth/youtube.readonly",null,this,f->{
     try{String token=f.getResult().getString(AccountManager.KEY_AUTHTOKEN);result("googleReady",token==null?"":token);}
     catch(Exception e){result("googleReady","");}
    },null);
   }catch(Exception e){result("googleReady","");}
  }
 }
}
