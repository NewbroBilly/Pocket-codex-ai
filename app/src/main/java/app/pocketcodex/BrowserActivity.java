package app.pocketcodex;

import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import android.graphics.Color;

public class BrowserActivity extends Activity {
  WebView web; EditText address; int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
  public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(17,18,20)); LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.rgb(17,18,20));LinearLayout bar=new LinearLayout(this);bar.setPadding(dp(8),dp(8),dp(8),dp(8));address=new EditText(this);address.setSingleLine(true);address.setTextColor(Color.WHITE);address.setHintTextColor(Color.GRAY);address.setHint("Введите адрес сайта");address.setText("https://");bar.addView(address,new LinearLayout.LayoutParams(0,dp(48),1));Button go=new Button(this);go.setText("Перейти");bar.addView(go);root.addView(bar);web=new WebView(this);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.setWebViewClient(new WebViewClient());web.setDownloadListener((url,ua,cd,mime,len)->{try{DownloadManager.Request req=new DownloadManager.Request(android.net.Uri.parse(url));req.setMimeType(mime);req.addRequestHeader("User-Agent",ua);String name=android.webkit.URLUtil.guessFileName(url,cd,mime);req.setTitle(name);req.setDescription("Загрузка Pocket Codex");req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);req.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,name);((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);Toast.makeText(this,"Загрузка добавлена: "+name,Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,"Не удалось загрузить: "+e.getMessage(),Toast.LENGTH_LONG).show();}});root.addView(web,new LinearLayout.LayoutParams(-1,0,1));LinearLayout nav=new LinearLayout(this);Button back=new Button(this);back.setText("←");Button forward=new Button(this);forward.setText("→");Button reload=new Button(this);reload.setText("⟳");Button home=new Button(this);home.setText("Чат");nav.addView(back);nav.addView(forward);nav.addView(reload);nav.addView(home);root.addView(nav);setContentView(root);go.setOnClickListener(v->loadAddress());address.setOnEditorActionListener((v,a,e)->{loadAddress();return true;});back.setOnClickListener(v->{if(web.canGoBack())web.goBack();});forward.setOnClickListener(v->{if(web.canGoForward())web.goForward();});reload.setOnClickListener(v->web.reload());home.setOnClickListener(v->finish());web.loadUrl("https://www.google.com");}
  void loadAddress(){String s=address.getText().toString().trim();if(!s.matches("(?i)^https?://.*"))s="https://"+s;web.loadUrl(s);}
  public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
}