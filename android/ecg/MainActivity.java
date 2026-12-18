package com.mousasafi.ecglab;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.webkit.*;import android.widget.*;import android.print.*;
public class MainActivity extends Activity {
  WebView web; ValueCallback<Uri[]> chooser; static final String HOME="https://appassets.androidplatform.net/index.html";
  public void onCreate(Bundle state){super.onCreate(state);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(0,40,0,24);web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,-1));setContentView(root);
    web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(true);web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    web.setWebViewClient(new WebViewClient(){
      public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){if(HOME.equals(r.getUrl().toString()))try{return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));}catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream("Resource unavailable".getBytes()));}return null;}
      public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){Uri u=r.getUrl();if(HOME.equals(u.toString()))return false;if("https".equals(u.getScheme()))try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){Toast.makeText(MainActivity.this,"Browser unavailable",Toast.LENGTH_SHORT).show();}return true;}
    });
    web.setWebChromeClient(new WebChromeClient(){public boolean onJsConfirm(WebView v,String url,String message,JsResult result){new AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton(android.R.string.ok,(d,w)->result.confirm()).setNegativeButton(android.R.string.cancel,(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams p){if(!HOME.equals(view.getUrl()))return false;if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp"});i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivityForResult(i,41);}catch(Exception e){chooser.onReceiveValue(null);chooser=null;}return true;}});
    web.addJavascriptInterface(new PrintBridge(),"SafiPrint");web.loadUrl(HOME);
  }
  class PrintBridge { @JavascriptInterface public void print(){runOnUiThread(()->{PrintManager pm=(PrintManager)getSystemService(PRINT_SERVICE);pm.print("Safi ECG Review",web.createPrintDocumentAdapter("Safi ECG Review"),new PrintAttributes.Builder().build());});}}
  protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==41&&chooser!=null){Uri u=(result==RESULT_OK&&data!=null)?data.getData():null;chooser.onReceiveValue(u==null?null:new Uri[]{u});chooser=null;}}
  public void onBackPressed(){web.evaluateJavascript("go('home')",null);}
  protected void onDestroy(){if(chooser!=null)chooser.onReceiveValue(null);web.destroy();super.onDestroy();}
}
