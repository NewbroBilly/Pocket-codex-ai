package app.pocketcodex;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
  int BG=Color.rgb(17,18,20), PANEL=Color.rgb(28,29,32), CARD=Color.rgb(36,37,41), FG=Color.rgb(238,239,242), MUTED=Color.rgb(151,154,163), GREEN=Color.rgb(25,160,110); String themeMode="system";
  LinearLayout root, side, chat, messages; EditText prompt; TextView projectLabel; String apiUrl="https://api.openai.com/v1", model="gpt-4o-mini", apiKey=""; Uri folder; ExecutorService pool=Executors.newSingleThreadExecutor(); JSONArray conversation=new JSONArray(); float temperature=0.7f; int chatFont=14; String personality="Практичный помощник по разработке";
  int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
  public void onCreate(Bundle b){super.onCreate(b); apiUrl=getPreferences(0).getString("url",apiUrl);apiKey=getPreferences(0).getString("key","");model=getPreferences(0).getString("model",model);temperature=getPreferences(0).getFloat("temperature",0.7f);chatFont=getPreferences(0).getInt("chat_font",14);personality=getPreferences(0).getString("personality","Практичный помощник по разработке");themeMode=getPreferences(0).getString("theme","system");applyTheme();try{conversation=new JSONArray(getPreferences(0).getString("conversation","[]"));}catch(Exception e){conversation=new JSONArray();}getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);showHome();}
  void applyTheme(){boolean dark=themeMode.equals("dark")||(themeMode.equals("system")&&(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES);BG=dark?Color.rgb(17,18,20):Color.rgb(248,249,251);PANEL=dark?Color.rgb(28,29,32):Color.rgb(235,237,241);CARD=dark?Color.rgb(36,37,41):Color.rgb(226,229,234);FG=dark?Color.rgb(238,239,242):Color.rgb(30,32,36);MUTED=dark?Color.rgb(151,154,163):Color.rgb(100,104,112);GREEN=Color.rgb(25,160,110);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
  GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
  TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
  LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
  void pad(View v,int a){v.setPadding(dp(a),dp(a),dp(a),dp(a));}
  void showHome(){
    root=col();root.setBackgroundColor(BG);setContentView(root);
    LinearLayout top=row();top.setPadding(dp(16),dp(12),dp(16),dp(12));top.setBackgroundColor(BG);
    TextView menu=text("☰",24,FG);top.addView(menu);menu.setOnClickListener(v->toggleSide());
    TextView title=text("  Pocket Codex",20,FG);title.setTypeface(null,Typeface.BOLD);top.addView(title,new LinearLayout.LayoutParams(0,dp(42),1));
    TextView browser=text("🌐",21,FG);top.addView(browser);browser.setOnClickListener(v->startActivity(new Intent(this,BrowserActivity.class))); TextView terminal=text(" >_",18,FG);terminal.setPadding(dp(8),0,dp(8),0);top.addView(terminal);terminal.setOnClickListener(v->startActivity(new Intent(this,TerminalActivity.class))); TextView settings=text("⚙",23,FG);top.addView(settings);settings.setOnClickListener(v->settings());
    root.addView(top);
    ScrollView scroll=new ScrollView(this);chat=col();chat.setGravity(Gravity.CENTER_HORIZONTAL);chat.setPadding(dp(20),dp(36),dp(20),dp(16));scroll.addView(chat,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    TextView logo=text("◈",42,FG);logo.setGravity(Gravity.CENTER);chat.addView(logo);
    TextView hello=text("Что будем создавать?",25,FG);hello.setTypeface(null,Typeface.BOLD);hello.setGravity(Gravity.CENTER);chat.addView(hello);
    TextView sub=text("Опиши задачу — помощник изучит проект и предложит изменения.",14,MUTED);sub.setGravity(Gravity.CENTER);sub.setPadding(0,dp(8),0,dp(24));chat.addView(sub);
    LinearLayout chips=row();chips.setGravity(Gravity.CENTER); for(String s:new String[]{"Напиши код","Найди ошибку","Объясни проект"}){TextView c=text(s,12,FG);c.setBackground(bg(CARD,18));pad(c,10);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(dp(3),0,dp(3),0);chips.addView(c,p);c.setOnClickListener(v->{prompt.setText(s+": ");prompt.requestFocus();});} chat.addView(chips);
    LinearLayout composer=col();composer.setPadding(dp(12),dp(8),dp(12),dp(10));composer.setBackgroundColor(BG);
    LinearLayout inputBox=col();inputBox.setBackground(bg(CARD,20));inputBox.setPadding(dp(12),dp(8),dp(12),dp(8));
    prompt=new EditText(this);prompt.setTextColor(FG);prompt.setHintTextColor(MUTED);prompt.setHint("Спросить что-нибудь…");prompt.setTextSize(chatFont);prompt.setMinLines(2);prompt.setMaxLines(5);prompt.setBackgroundColor(Color.TRANSPARENT);inputBox.addView(prompt,new LinearLayout.LayoutParams(-1,-2));
    LinearLayout actions=row();TextView attach=text("＋",24,MUTED);actions.addView(attach);attach.setOnClickListener(v->pickFolder());
    projectLabel=text(folder==null?"  Выбрать проект":"  Проект выбран",12,MUTED);projectLabel.setTextColor(MUTED);projectLabel.setTextSize(12);actions.addView(projectLabel,new LinearLayout.LayoutParams(0,dp(42),1));
    TextView send=text("↑",24,Color.WHITE);send.setGravity(Gravity.CENTER);send.setBackground(bg(GREEN,24));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(42),dp(42));actions.addView(send,sp);send.setOnClickListener(v->sendPrompt());
    inputBox.addView(actions);composer.addView(inputBox);root.addView(composer);for(int i=0;i<conversation.length();i++){JSONObject item=conversation.optJSONObject(i);if(item!=null)addMessage("assistant".equals(item.optString("role"))?"Pocket Codex":"Вы",item.optString("content"));}
  }
  void toggleSide(){
    if(side!=null){root.removeView(side);side=null;return;}
    side=col();side.setBackgroundColor(PANEL);side.setPadding(dp(18),dp(12),dp(18),dp(18));
    TextView newChat=text("+  Новый чат",16,FG);pad(newChat,14);side.addView(newChat);newChat.setOnClickListener(v->{conversation=new JSONArray();saveConversation();side=null;showHome();});
    TextView projects=text("ПРОЕКТЫ",11,MUTED);projects.setPadding(dp(12),dp(22),0,dp(8));side.addView(projects);
    TextView pick=text("▣  Открыть папку проекта",14,FG);pad(pick,12);side.addView(pick);pick.setOnClickListener(v->pickFolder());
    TextView history=text("ИСТОРИЯ",11,MUTED);history.setPadding(dp(12),dp(22),0,dp(8));side.addView(history);
    TextView empty=text("Пока нет диалогов",13,MUTED);pad(empty,12);side.addView(empty);
    root.addView(side,1,new LinearLayout.LayoutParams(-1,0,1));
  }
  void settings(){
    apiUrl=getPreferences(0).getString("url",apiUrl);apiKey=getPreferences(0).getString("key","");model=getPreferences(0).getString("model",model);
    LinearLayout form=col();form.setPadding(dp(20),dp(12),dp(20),dp(8)); Button theme=new Button(this);theme.setText("Тема: "+themeLabel());form.addView(theme);theme.setOnClickListener(v->chooseTheme()); Button plugins=new Button(this);plugins.setText("Плагины и инструменты");form.addView(plugins);plugins.setOnClickListener(v->showPlugins());
    EditText url=field("API URL",apiUrl), key=field("API key",apiKey), mod=field("Model",model), temp=field("Temperature (0–2)",String.valueOf(temperature)), font=field("Размер текста чата (12–22)",String.valueOf(chatFont));key.setInputType(129);
    form.addView(url);form.addView(key);form.addView(mod);form.addView(temp);form.addView(font); Button persona=new Button(this);persona.setText("Стиль ответа: "+personality);form.addView(persona);persona.setOnClickListener(v->choosePersonality()); Button clear=new Button(this);clear.setText("Очистить историю чата");form.addView(clear);clear.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Удалить сохранённую историю этого чата?").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(dd,ww)->{conversation=new JSONArray();saveConversation();showHome();}).show());
    Button access=new Button(this);access.setText("Уровень доступа: "+accessModeLabel());form.addView(access);access.setOnClickListener(v->accessModes());
    Button androidAccess=new Button(this);androidAccess.setText("Открыть разрешения Android");form.addView(androidAccess);androidAccess.setOnClickListener(v->{try{startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception e){Toast.makeText(this,"Не удалось открыть настройки",Toast.LENGTH_SHORT).show();}}); Button bgMode=new Button(this);bgMode.setText("Запустить фоновый режим");form.addView(bgMode);bgMode.setOnClickListener(v->{try{Intent service=new Intent(this,BackgroundTaskService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(service);else startService(service);Toast.makeText(this,"Фоновый режим запущен",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Не удалось запустить: "+e.getMessage(),Toast.LENGTH_LONG).show();}});
    new AlertDialog.Builder(this).setTitle("Настройки модели и доступа").setView(form).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{apiUrl=url.getText().toString().trim();apiKey=key.getText().toString().trim();model=mod.getText().toString().trim();try{temperature=Math.max(0f,Math.min(2f,Float.parseFloat(temp.getText().toString().trim())));}catch(Exception ex){temperature=0.7f;}try{chatFont=Math.max(12,Math.min(22,Integer.parseInt(font.getText().toString().trim())));}catch(Exception ex){chatFont=14;}getPreferences(0).edit().putString("url",apiUrl).putString("key",apiKey).putString("model",model).putFloat("temperature",temperature).putInt("chat_font",chatFont).putString("personality",personality).apply();}).show();
  }
  String themeLabel(){return themeMode.equals("system")?"Как в системе":(themeMode.equals("dark")?"Тёмная":"Светлая");}
  void chooseTheme(){String[] opts={"По системе","Тёмная","Светлая"};new AlertDialog.Builder(this).setTitle("Оформление").setSingleChoiceItems(opts,themeMode.equals("system")?0:(themeMode.equals("dark")?1:2),(d,w)->{themeMode=w==0?"system":(w==1?"dark":"light");getPreferences(0).edit().putString("theme",themeMode).apply();applyTheme();d.dismiss();showHome();}).setNegativeButton("Отмена",null).show();}
  void showPlugins(){LinearLayout box=col();box.setPadding(dp(18),dp(12),dp(18),dp(12));String[] tools={"Встроенный браузер","Локальный терминал","Работа с папкой проекта"};for(String item:tools){TextView itemView=text("✓  "+item,15,FG);pad(itemView,12);box.addView(itemView);}TextView note=text("Внешние интеграции Codex (GitHub, облачные сервисы и сторонние плагины) пока не подключены. Здесь показаны инструменты, которые доступны в приложении.",13,MUTED);note.setPadding(dp(8),dp(12),dp(8),dp(8));box.addView(note);new AlertDialog.Builder(this).setTitle("Инструменты и плагины").setView(box).setPositiveButton("Открыть браузер",(d,w)->startActivity(new Intent(this,BrowserActivity.class))).setNegativeButton("Закрыть",null).show();}
  String accessModeLabel(){String m=ConsentManager.getMode(this);if(ConsentManager.MODE_FULL.equals(m))return "Полный";if(ConsentManager.MODE_FULL_CONFIRM.equals(m))return "Полный с подтверждением";return "Ограниченный";}
  void accessModes(){
    String[] choices={"Ограниченный доступ","Полный доступ с подтверждением каждого сильного действия","Полный доступ (пользователь разрешает системные разрешения отдельно)"};
    String mode=ConsentManager.getMode(this);int selected=ConsentManager.MODE_FULL.equals(mode)?2:(ConsentManager.MODE_FULL_CONFIRM.equals(mode)?1:0);
    new AlertDialog.Builder(this).setTitle("Выбрать уровень доступа").setSingleChoiceItems(choices,selected,(d,which)->{String value=which==2?ConsentManager.MODE_FULL:(which==1?ConsentManager.MODE_FULL_CONFIRM:ConsentManager.MODE_LIMITED);getPreferences(0).edit().putString("access_mode",value).apply();d.dismiss();Toast.makeText(this,"Режим: "+choices[which],Toast.LENGTH_LONG).show();}).setNegativeButton("Закрыть",null).show();
  }
  void choosePersonality(){String[] choices={"Практичный помощник по разработке","Кратко и по делу","Подробный объясняющий наставник","Творческий помощник"};new AlertDialog.Builder(this).setTitle("Стиль ответов").setItems(choices,(d,which)->{personality=choices[which];getPreferences(0).edit().putString("personality",personality).apply();Toast.makeText(this,"Стиль: "+personality,Toast.LENGTH_SHORT).show();}).show();}
  EditText field(String hint,String value){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);e.setTextColor(FG);e.setHintTextColor(MUTED);return e;}
  void pickFolder(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);startActivityForResult(i,41);}
  protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==41&&c==RESULT_OK&&d!=null){folder=d.getData();getContentResolver().takePersistableUriPermission(folder,d.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));if(projectLabel!=null)projectLabel.setText("  Папка подключена");}}
  void addMessage(String who,String body){TextView t=text(who+"\n"+body,14,FG);t.setBackground(bg(who.equals("Вы")?CARD:PANEL,16));t.setPadding(dp(14),dp(12),dp(14),dp(12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,dp(8));chat.addView(t,p);}
  void saveConversation(){getPreferences(0).edit().putString("conversation",conversation.toString()).apply();}
  JSONArray copyConversation(){try{return new JSONArray(conversation.toString());}catch(Exception e){return new JSONArray();}}
  void sendPrompt(){String q=prompt.getText().toString().trim();if(q.isEmpty())return;prompt.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(prompt.getWindowToken(),0);addMessage("Вы",q);if(apiKey.isEmpty()){addMessage("Pocket Codex","Откройте ⚙ и укажите API URL, ключ и модель.");return;}try{JSONObject user=new JSONObject();user.put("role","user");user.put("content",q);conversation.put(user);saveConversation();}catch(Exception ignored){}TextView loading=text("Думаю…",14,MUTED);chat.addView(loading);JSONArray snapshot=copyConversation();pool.execute(()->{String answer=callApi(snapshot);runOnUiThread(()->{chat.removeView(loading);addMessage("Pocket Codex",answer);try{JSONObject assistant=new JSONObject();assistant.put("role","assistant");assistant.put("content",answer);conversation.put(assistant);saveConversation();}catch(Exception ignored){}});});}
  String callApi(JSONArray a){HttpURLConnection c=null;try{URL u=new URL(apiUrl.replaceAll("/+$","")+"/chat/completions");c=(HttpURLConnection)u.openConnection();c.setRequestMethod("POST");c.setConnectTimeout(20000);c.setReadTimeout(60000);c.setDoOutput(true);c.setRequestProperty("Authorization","Bearer "+apiKey);c.setRequestProperty("Content-Type","application/json");JSONObject payload=new JSONObject();payload.put("model",model);JSONArray contextual=new JSONArray();JSONObject sys=new JSONObject();sys.put("role","system");sys.put("content",personality+"; делай ответы понятными, безопасными и практичными.");contextual.put(sys);for(int i=0;i<a.length();i++)contextual.put(a.get(i));payload.put("messages",contextual);payload.put("temperature",temperature);try(OutputStream os=c.getOutputStream()){os.write(payload.toString().getBytes("UTF-8"));}InputStream in=c.getResponseCode()<400?c.getInputStream():c.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();in.transferTo(out);JSONObject result=new JSONObject(out.toString("UTF-8"));if(c.getResponseCode()>=400)return "API "+c.getResponseCode()+": "+result.optString("error",result.toString());return result.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content","Пустой ответ");}catch(Exception e){return "Ошибка соединения: "+e.getMessage();}finally{if(c!=null)c.disconnect();}}
}
