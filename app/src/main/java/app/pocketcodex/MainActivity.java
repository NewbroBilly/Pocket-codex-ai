package app.pocketcodex;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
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
  LinearLayout root, side, chat, messages; Dialog sideDialog; EditText prompt; TextView projectLabel; String apiUrl="https://api.openai.com/v1", model="gpt-4o-mini", apiKey=""; String reasoningEffort="none", pendingImageData="", pendingFileContent="", pendingFileName=""; TextView pendingAttachLabel; Uri folder; ExecutorService pool=Executors.newSingleThreadExecutor(); JSONArray conversation=new JSONArray(); float temperature=0.7f; int chatFont=14; String currentChatId=""; String personality="Практичный помощник по разработке";
  int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
  public void onCreate(Bundle b){super.onCreate(b); apiUrl=getPreferences(0).getString("url",apiUrl);apiKey=getPreferences(0).getString("key","");model=getPreferences(0).getString("model",model);temperature=getPreferences(0).getFloat("temperature",0.7f);chatFont=getPreferences(0).getInt("chat_font",14);personality=getPreferences(0).getString("personality","Практичный помощник по разработке");themeMode=getPreferences(0).getString("theme","system");reasoningEffort=getPreferences(0).getString("reasoning_effort","none");String savedTree=getPreferences(0).getString("project_tree_uri","");if(!savedTree.isEmpty())folder=Uri.parse(savedTree);currentChatId=getPreferences(0).getString("current_chat_id","main");applyTheme();try{conversation=new JSONArray(getPreferences(0).getString("conversation_"+currentChatId,getPreferences(0).getString("conversation","[]")));}catch(Exception e){conversation=new JSONArray();}getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);applyChatProtection();showHome();}
  void applyTheme(){boolean dark=themeMode.equals("dark")||(themeMode.equals("system")&&(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES);BG=dark?Color.rgb(17,18,20):Color.rgb(248,249,251);PANEL=dark?Color.rgb(28,29,32):Color.rgb(235,237,241);CARD=dark?Color.rgb(36,37,41):Color.rgb(226,229,234);FG=dark?Color.rgb(238,239,242):Color.rgb(30,32,36);MUTED=dark?Color.rgb(151,154,163):Color.rgb(100,104,112);GREEN=Color.rgb(25,160,110);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
  GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
  TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
  LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
  void pad(View v,int a){v.setPadding(dp(a),dp(a),dp(a),dp(a));}
  void enterAnim(View v,long delay){v.setAlpha(0f);v.setTranslationY(dp(14));v.animate().alpha(1f).translationY(0).setStartDelay(delay).setDuration(320).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
  void iconTap(View v){v.setOnTouchListener((view,event)->{if(event.getAction()==MotionEvent.ACTION_DOWN)view.animate().scaleX(.88f).scaleY(.88f).setDuration(90).start();else if(event.getAction()==MotionEvent.ACTION_UP||event.getAction()==MotionEvent.ACTION_CANCEL)view.animate().scaleX(1f).scaleY(1f).setDuration(170).setInterpolator(new android.view.animation.OvershootInterpolator()).start();return false;});}
  void ripple(View v){android.util.TypedValue out=new android.util.TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackground,out,true);if(out.resourceId!=0)v.setForeground(getDrawable(out.resourceId));iconTap(v);}
  void decorateButton(Button b){b.setAllCaps(false);b.setTextSize(14);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setTextColor(FG);b.setBackground(bg(CARD,16));b.setPadding(dp(16),dp(12),dp(16),dp(12));ripple(b);}
  class GlyphView extends View {String kind;Paint paint=new Paint(3);GlyphView(String k,int color){super(MainActivity.this);kind=k;paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);}protected void onDraw(Canvas canvas){super.onDraw(canvas);float cx=getWidth()/2f,cy=getHeight()/2f,s=getResources().getDisplayMetrics().density;if(kind.equals("mic")){canvas.drawRoundRect(cx-4*s,cy-10*s,cx+4*s,cy+4*s,4*s,4*s,paint);canvas.drawArc(cx-9*s,cy-5*s,cx+9*s,cy+10*s,0,180,false,paint);canvas.drawLine(cx,cy+10*s,cx,cy+14*s,paint);canvas.drawLine(cx-5*s,cy+14*s,cx+5*s,cy+14*s,paint);}else if(kind.equals("wave")){paint.setStyle(Paint.Style.FILL);float[] heights={5,10,16,9,13,6,11};for(int i=0;i<heights.length;i++){float x=cx+(i-3)*4*s;canvas.drawRoundRect(x-s,cy-heights[i]*s/2,x+s,cy+heights[i]*s/2,s,s,paint);}}else if(kind.equals("compose")){canvas.drawRoundRect(cx-9*s,cy-10*s,cx+7*s,cy+8*s,3*s,3*s,paint);canvas.drawLine(cx-4*s,cy+5*s,cx+11*s,cy-10*s,paint);canvas.drawLine(cx+7*s,cy-12*s,cx+12*s,cy-7*s,paint);}else if(kind.equals("send")){Path p=new Path();p.moveTo(cx-7*s,cy);p.lineTo(cx+7*s,cy);p.moveTo(cx+2*s,cy-5*s);p.lineTo(cx+7*s,cy);p.lineTo(cx+2*s,cy+5*s);canvas.drawPath(p,paint);}}}
  View glyph(String kind,int color){return new GlyphView(kind,color);}
  void showHome(){
    applyTheme();applyChatProtection();
    root=col();root.setBackgroundColor(BG);setContentView(root);
    LinearLayout top=row();top.setPadding(dp(14),dp(9),dp(14),dp(7));
    TextView menu=text("☰",23,FG);menu.setGravity(Gravity.CENTER);menu.setBackground(bg(CARD,40));menu.setPadding(dp(14),dp(9),dp(14),dp(9));menu.setElevation(dp(1));iconTap(menu);top.addView(menu);menu.setOnClickListener(v->toggleSide());
    TextView title=text("Pocket Codex  ▾",18,FG);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams titleP=new LinearLayout.LayoutParams(0,dp(48),1);titleP.leftMargin=dp(12);top.addView(title,titleP);title.setOnClickListener(v->settings());
    TextView compose=text("✎",22,FG);compose.setGravity(Gravity.CENTER);compose.setBackground(bg(CARD,40));compose.setPadding(dp(13),dp(9),dp(13),dp(9));iconTap(compose);top.addView(compose);compose.setOnClickListener(v->createNewChat());
    TextView more=text("⋮",25,FG);more.setGravity(Gravity.CENTER);more.setBackground(bg(CARD,40));more.setPadding(dp(8),dp(7),dp(8),dp(7));iconTap(more);LinearLayout.LayoutParams moreP=new LinearLayout.LayoutParams(dp(42),dp(44));moreP.leftMargin=dp(6);top.addView(more,moreP);more.setOnClickListener(v->showChatMenu(more));root.addView(top);
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);chat=col();chat.setPadding(dp(18),dp(8),dp(18),dp(16));scroll.addView(chat,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    if(conversation.length()==0){
      LinearLayout welcome=col();welcome.setTag("welcome");welcome.setGravity(Gravity.CENTER_VERTICAL);
      LinearLayout heading=col();heading.setGravity(Gravity.CENTER);TextView hello=text("Чем могу помочь?",27,FG);hello.setTypeface(Typeface.DEFAULT,Typeface.BOLD);hello.setGravity(Gravity.CENTER);heading.addView(hello);
      TextView sub=text("Спроси что угодно",15,MUTED);sub.setGravity(Gravity.CENTER);LinearLayout.LayoutParams subP=new LinearLayout.LayoutParams(-2,-2);subP.topMargin=dp(8);heading.addView(sub,subP);
      welcome.addView(heading,new LinearLayout.LayoutParams(-1,0,1));
      LinearLayout suggestions=col();suggestions.setPadding(dp(2),0,dp(2),dp(8));
      addSuggestion(suggestions,"✦","Узнать что-то новое","Объясни интересную тему простыми словами");
      addSuggestion(suggestions,"▧","Создать изображение","Помоги придумать визуальную идею");
      addSuggestion(suggestions,"✎","Напиши или отредактируй","Напиши или отредактируй текст");
      welcome.addView(suggestions);chat.addView(welcome,new LinearLayout.LayoutParams(-1,0,1));
    }else{
      for(int i=0;i<conversation.length();i++){JSONObject item=conversation.optJSONObject(i);if(item!=null){Object body=item.opt("content");String shown=body instanceof JSONArray?"📷 Изображение\n"+item.optString("display_text",""):String.valueOf(body==JSONObject.NULL?"":body);addMessage("assistant".equals(item.optString("role"))?"Pocket Codex":"Вы",shown);}}
    }
    LinearLayout composerWrap=col();composerWrap.setPadding(dp(12),dp(4),dp(12),dp(8));composerWrap.setBackgroundColor(BG);
    if(!pendingFileName.isEmpty()){pendingAttachLabel=text("📎  "+pendingFileName+"   ×",12,MUTED);pendingAttachLabel.setPadding(dp(14),dp(5),dp(14),dp(7));composerWrap.addView(pendingAttachLabel);pendingAttachLabel.setOnClickListener(v->{pendingFileName="";pendingFileContent="";pendingImageData="";showHome();});}
    LinearLayout box=row();box.setGravity(Gravity.CENTER_VERTICAL);box.setBackground(bg(CARD,30));box.setPadding(dp(7),dp(5),dp(7),dp(5));box.setElevation(dp(1));
    TextView plus=text("＋",28,FG);plus.setGravity(Gravity.CENTER);plus.setPadding(dp(4),0,dp(5),0);iconTap(plus);box.addView(plus);plus.setOnClickListener(v->showAttachMenu());
    prompt=new EditText(this);prompt.setTextColor(FG);prompt.setHintTextColor(MUTED);prompt.setHint(conversation.length()==0?"Спросить Pocket Codex":"Сообщение");prompt.setTextSize(16);prompt.setSingleLine(false);prompt.setMinLines(1);prompt.setMaxLines(4);prompt.setBackgroundColor(Color.TRANSPARENT);prompt.setPadding(dp(6),dp(8),dp(6),dp(8));prompt.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    prompt.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){View welcome=chat.findViewWithTag("welcome");if(welcome!=null&&s.length()>0)welcome.setVisibility(View.GONE);}public void afterTextChanged(Editable e){}});
    box.addView(prompt,new LinearLayout.LayoutParams(0,-2,1));
    TextView mic=text("♩",22,FG);mic.setGravity(Gravity.CENTER);box.addView(mic,new LinearLayout.LayoutParams(dp(38),dp(42)));mic.setOnClickListener(v->Toast.makeText(this,"Для диктовки используй микрофон клавиатуры Android.",Toast.LENGTH_SHORT).show());
    TextView send=text(prompt.getText().length()>0?"↑":"●",25,Color.WHITE);send.setGravity(Gravity.CENTER);send.setBackground(bg(Color.rgb(55,125,245),40));box.addView(send,new LinearLayout.LayoutParams(dp(42),dp(42)));send.setOnClickListener(v->{if(prompt.getText().toString().trim().isEmpty())Toast.makeText(this,"Введи сообщение, чтобы отправить его.",Toast.LENGTH_SHORT).show();else sendPrompt();});
    prompt.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){send.setText(s.length()>0?"↑":"●");}public void afterTextChanged(Editable e){}});
    composerWrap.addView(box);LinearLayout bottom=row();bottom.setPadding(dp(4),dp(7),dp(4),0);
    TextView effort=text(thinkingLabel()+"  ▾",12,MUTED);effort.setPadding(dp(10),dp(6),dp(10),dp(6));effort.setBackground(bg(PANEL,18));bottom.addView(effort);effort.setOnClickListener(v->showThinkingOptions());
    TextView modelChip=text(model,11,MUTED);modelChip.setPadding(dp(10),dp(6),dp(10),dp(6));LinearLayout.LayoutParams mc=new LinearLayout.LayoutParams(-2,-2);mc.leftMargin=dp(6);bottom.addView(modelChip,mc);modelChip.setOnClickListener(v->settings());
    composerWrap.addView(bottom);root.addView(composerWrap);
  }
  String thinkingLabel(){if("low".equals(reasoningEffort))return "Размышлять · Быстро";if("medium".equals(reasoningEffort))return "Размышлять · Стандартно";if("high".equals(reasoningEffort))return "Размышлять · Глубоко";if("xhigh".equals(reasoningEffort))return "Размышлять · Максимально";return "Размышления: выкл.";}
  void showThinkingOptions(){
    String[] labels={"Обычный ответ","Быстро","Стандартно","Глубоко","Максимально"};
    String[] values={"none","low","medium","high","xhigh"};int checked=0;for(int i=0;i<values.length;i++)if(values[i].equals(reasoningEffort))checked=i;
    new AlertDialog.Builder(this).setTitle("Глубина размышления").setSingleChoiceItems(labels,checked,(d,w)->{reasoningEffort=values[w];getPreferences(0).edit().putString("reasoning_effort",reasoningEffort).apply();d.dismiss();showHome();}).setNegativeButton("Закрыть",null).show();
  }
  void showAttachMenu(){
    Dialog dialog=new Dialog(this);LinearLayout panel=col();panel.setPadding(dp(16),dp(14),dp(16),dp(16));panel.setBackground(bg(PANEL,26));
    TextView head=text("Добавить в сообщение",17,FG);head.setTypeface(null,Typeface.BOLD);head.setPadding(dp(8),dp(4),dp(8),dp(10));panel.addView(head);
    addSheetRow(panel,"▣","Камера",()->{dialog.dismiss();try{startActivityForResult(new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),45);}catch(Exception e){Toast.makeText(this,"Камера недоступна",Toast.LENGTH_SHORT).show();}});
    addSheetRow(panel,"▧","Фото",()->{dialog.dismiss();Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(i,44);});
    addSheetRow(panel,"⌁","Файлы",()->{dialog.dismiss();Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,46);});
    addSheetRow(panel,"▱","Папка проекта",()->{dialog.dismiss();pickFolder();});\n    addSheetRow(panel,"◇","Плагины",()->{dialog.dismiss();showPlugins();});
    View divider=new View(this);divider.setBackgroundColor(MUTED);LinearLayout.LayoutParams dpv=new LinearLayout.LayoutParams(-1,dp(1));dpv.setMargins(dp(8),dp(8),dp(8),dp(8));panel.addView(divider,dpv);
    addSheetRow(panel,"◉",thinkingLabel(),()->{dialog.dismiss();showThinkingOptions();});
    TextView note=text("Уровень размышления применяется к следующим запросам, если выбранная модель и API поддерживают reasoning_effort.",11,MUTED);note.setPadding(dp(12),dp(4),dp(12),0);panel.addView(note);
    dialog.setContentView(panel);Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.BOTTOM);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams lp=w.getAttributes();lp.dimAmount=.28f;w.setAttributes(lp);}dialog.show();if(w!=null)w.setLayout(getResources().getDisplayMetrics().widthPixels-dp(24),-2);
  }
  void addSheetRow(LinearLayout parent,String symbol,String label,Runnable action){LinearLayout item=row();item.setPadding(dp(8),dp(9),dp(8),dp(9));TextView icon=text(symbol,22,FG);icon.setGravity(Gravity.CENTER);icon.setBackground(bg(CARD,40));item.addView(icon,new LinearLayout.LayoutParams(dp(46),dp(46)));TextView name=text(label,16,FG);name.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=dp(14);item.addView(name,p);ripple(item);parent.addView(item);item.setOnClickListener(v->action.run());}
  void showChatMenu(View anchor){
    android.widget.PopupMenu menu=new android.widget.PopupMenu(this,anchor);
    menu.getMenu().add("Поделиться").setOnMenuItemClickListener(i->{shareCurrentChat();return true;});
    boolean pinned=getPreferences(0).getBoolean("pinned_"+currentChatId,false);menu.getMenu().add(pinned?"Открепить чат":"Закрепить").setOnMenuItemClickListener(i->{getPreferences(0).edit().putBoolean("pinned_"+currentChatId,!pinned).apply();Toast.makeText(this,pinned?"Чат откреплён":"Чат закреплён",Toast.LENGTH_SHORT).show();return true;});
    boolean protectedChat=getPreferences(0).getBoolean("protected_"+currentChatId,false);menu.getMenu().add(protectedChat?"Разрешить снимки экрана":"Защитить от снимков экрана").setOnMenuItemClickListener(i->{getPreferences(0).edit().putBoolean("protected_"+currentChatId,!protectedChat).apply();applyChatProtection();Toast.makeText(this,protectedChat?"Защита снимков выключена":"Снимки экрана скрыты для этого чата",Toast.LENGTH_SHORT).show();return true;});
    menu.getMenu().add("Добавить в проект").setOnMenuItemClickListener(i->{pickFolder();return true;});
    menu.getMenu().add("Найти в чате").setOnMenuItemClickListener(i->{findInChat();return true;});
    menu.getMenu().add("Архивировать").setOnMenuItemClickListener(i->{getPreferences(0).edit().putBoolean("archived_"+currentChatId,true).apply();createNewChat();return true;});
    menu.getMenu().add("Удалить").setOnMenuItemClickListener(i->{new AlertDialog.Builder(this).setTitle("Удалить чат?").setMessage("История этого чата будет удалена с устройства.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,w)->deleteCurrentChat()).show();return true;});
    menu.show();
  }
  void applyChatProtection(){if(getPreferences(0).getBoolean("protected_"+currentChatId,false))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);}
  void shareCurrentChat(){StringBuilder b=new StringBuilder();for(int i=0;i<conversation.length();i++){JSONObject o=conversation.optJSONObject(i);if(o!=null)b.append("assistant".equals(o.optString("role"))?"Pocket Codex: ":"Я: ").append(o.optString("display_text",String.valueOf(o.opt("content")))).append("\n\n");}Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,b.toString());startActivity(Intent.createChooser(send,"Поделиться чатом"));}
  void findInChat(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Текст для поиска");new AlertDialog.Builder(this).setTitle("Найти в чате").setView(input).setNegativeButton("Отмена",null).setPositiveButton("Найти",(d,w)->{String q=input.getText().toString().trim().toLowerCase();StringBuilder out=new StringBuilder();for(int i=0;i<conversation.length();i++){JSONObject o=conversation.optJSONObject(i);if(o!=null){String v=o.optString("display_text",String.valueOf(o.opt("content")));if(v.toLowerCase().contains(q))out.append(v).append("\n\n");}}new AlertDialog.Builder(this).setTitle("Результаты поиска").setMessage(out.length()==0?"Ничего не найдено":out.toString()).setPositiveButton("ОК",null).show();}).show();}
  void deleteCurrentChat(){String id=currentChatId;android.content.SharedPreferences.Editor e=getPreferences(0).edit();e.remove("conversation_"+id).remove("title_"+id).remove("pinned_"+id).remove("protected_"+id);JSONArray ids;try{ids=new JSONArray(getPreferences(0).getString("chat_ids","[]"));JSONArray keep=new JSONArray();for(int i=0;i<ids.length();i++)if(!id.equals(ids.optString(i)))keep.put(ids.optString(i));e.putString("chat_ids",keep.toString());}catch(Exception ignored){}e.apply();createNewChat();}
  void openImagePicker(){Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(i,44);}
  void handleImageUri(Uri uri){try{android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeStream(getContentResolver().openInputStream(uri));if(bitmap==null)throw new Exception("Не удалось прочитать изображение");int w=bitmap.getWidth(),h=bitmap.getHeight();float scale=Math.min(1f,1280f/Math.max(w,h));if(scale<1f)bitmap=android.graphics.Bitmap.createScaledBitmap(bitmap,Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),true);ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,72,out);pendingImageData="data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);pendingFileName="Изображение";pendingFileContent="";showHome();}catch(Exception e){Toast.makeText(this,"Не удалось прикрепить изображение: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
  void handleCameraResult(Intent data){try{android.graphics.Bitmap bitmap=(android.graphics.Bitmap)data.getExtras().get("data");if(bitmap==null)throw new Exception("Камера не вернула снимок");ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,72,out);pendingImageData="data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);pendingFileName="Фото с камеры";pendingFileContent="";showHome();}catch(Exception e){Toast.makeText(this,"Снимок не получен",Toast.LENGTH_SHORT).show();}}
  void handleFileUri(Uri uri){try{String mime=getContentResolver().getType(uri);String name=uri.getLastPathSegment();if(mime!=null&&mime.startsWith("image/")){handleImageUri(uri);return;}InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n,total=0;while((n=in.read(buf))>0&&total<65536){out.write(buf,0,n);total+=n;}in.close();String content=out.toString("UTF-8");if(content.indexOf(0)>=0)throw new Exception("Этот тип файла пока нельзя прочитать как текст.");pendingFileName=name==null?"Вложенный файл":name;pendingFileContent=content;pendingImageData="";showHome();}catch(Exception e){Toast.makeText(this,"Не удалось прикрепить файл: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
  void onImageSentClear(){pendingImageData="";pendingFileContent="";pendingFileName="";}

  void addSuggestion(LinearLayout parent,String iconText,String titleText,String starter){
    LinearLayout item=row();item.setPadding(dp(10),dp(10),dp(14),dp(10));item.setBackground(bg(CARD,18));
    TextView ico=text(iconText,22,FG);ico.setGravity(Gravity.CENTER);ico.setBackground(bg(PANEL,40));item.addView(ico,new LinearLayout.LayoutParams(dp(44),dp(44)));
    LinearLayout labels=col();labels.setGravity(Gravity.CENTER_VERTICAL);TextView title=text(titleText,15,FG);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);labels.addView(title);TextView desc=text(starter,12,MUTED);desc.setMaxLines(1);desc.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams d=new LinearLayout.LayoutParams(-1,-2);d.topMargin=dp(3);labels.addView(desc,d);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(12);item.addView(labels,lp);ripple(item);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.setMargins(0,dp(5),0,dp(5));parent.addView(item,ip);
    item.setOnClickListener(v->{prompt.setText(starter+": ");prompt.setSelection(prompt.getText().length());prompt.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(prompt,InputMethodManager.SHOW_IMPLICIT);});
  }
  void createNewChat(){conversation=new JSONArray();currentChatId="chat_"+System.currentTimeMillis();getPreferences(0).edit().putString("current_chat_id",currentChatId).putString("conversation_"+currentChatId,"[]").apply();saveConversation();showHome();}
  void loadChat(String id){currentChatId=id;try{conversation=new JSONArray(getPreferences(0).getString("conversation_"+id,"[]"));}catch(Exception e){conversation=new JSONArray();}getPreferences(0).edit().putString("current_chat_id",id).apply();if(sideDialog!=null){sideDialog.dismiss();sideDialog=null;}showHome();}
  void toggleSide(){
    if(sideDialog!=null&&sideDialog.isShowing()){sideDialog.dismiss();sideDialog=null;return;}
    LinearLayout drawer=col();drawer.setBackgroundColor(BG);drawer.setPadding(dp(14),dp(14),dp(12),dp(12));
    LinearLayout header=row();TextView brand=text("Pocket Codex",21,FG);brand.setTypeface(null,Typeface.BOLD);header.addView(brand,new LinearLayout.LayoutParams(0,dp(48),1));
    TextView search=text("⌕",27,FG);search.setGravity(Gravity.CENTER);search.setBackground(bg(CARD,40));header.addView(search,new LinearLayout.LayoutParams(dp(46),dp(46)));search.setOnClickListener(v->showChatSearch());drawer.addView(header);
    TextView newChat=text("＋   Новый чат",15,FG);newChat.setTypeface(null,Typeface.BOLD);newChat.setBackground(bg(Color.rgb(55,125,245),18));newChat.setTextColor(Color.WHITE);newChat.setPadding(dp(16),dp(14),dp(16),dp(14));LinearLayout.LayoutParams ncp=new LinearLayout.LayoutParams(-1,-2);ncp.setMargins(0,dp(12),0,dp(14));drawer.addView(newChat,ncp);newChat.setOnClickListener(v->{sideDialog.dismiss();sideDialog=null;createNewChat();});
    ScrollView scroll=new ScrollView(this);LinearLayout content=col();scroll.addView(content,new ScrollView.LayoutParams(-1,-2));drawer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    addSideItem(content,"▧","Изображения",()->{sideDialog.dismiss();sideDialog=null;openImagePicker();});
    addSideItem(content,"▤","Библиотека",()->{sideDialog.dismiss();sideDialog=null;new AlertDialog.Builder(this).setTitle("Библиотека").setMessage(pendingFileName.isEmpty()?"Здесь будут отображаться файлы, прикреплённые в текущем чате.":"Текущий файл: "+pendingFileName).setPositiveButton("ОК",null).show();});
    addSideItem(content,"☷","Настроить",()->{sideDialog.dismiss();sideDialog=null;settings();});
    addSideItem(content,"▱","Проекты",()->{sideDialog.dismiss();sideDialog=null;pickFolder();});
    addSideItem(content,"▣","Удалённо",()->new AlertDialog.Builder(this).setTitle("Удалённое управление").setMessage("Удалённое управление устройством пока не реализовано.").setPositiveButton("Понятно",null).show());
    addSideItem(content,"⌘","Ещё",()->{sideDialog.dismiss();sideDialog=null;showPlugins();});
    TextView pinnedHead=text("Закреплённое",15,FG);pinnedHead.setTypeface(null,Typeface.BOLD);pinnedHead.setPadding(dp(8),dp(20),0,dp(8));content.addView(pinnedHead);
    JSONArray ids;try{ids=new JSONArray(getPreferences(0).getString("chat_ids","[]"));}catch(Exception e){ids=new JSONArray();}
    boolean anyPinned=false;
    for(int ix=ids.length()-1;ix>=0;ix--){String id=ids.optString(ix,"");if(id.isEmpty()||getPreferences(0).getBoolean("archived_"+id,false)||!getPreferences(0).getBoolean("pinned_"+id,false))continue;anyPinned=true;addChatRow(content,id);}
    if(!anyPinned){TextView none=text("Нет закреплённых чатов",13,MUTED);none.setPadding(dp(12),dp(6),0,dp(8));content.addView(none);}
    TextView chatsHead=text("Чаты",15,FG);chatsHead.setTypeface(null,Typeface.BOLD);chatsHead.setPadding(dp(8),dp(20),0,dp(8));content.addView(chatsHead);
    for(int ix=ids.length()-1;ix>=0;ix--){String id=ids.optString(ix,"");if(id.isEmpty()||getPreferences(0).getBoolean("archived_"+id,false))continue;addChatRow(content,id);}
    LinearLayout footer=row();footer.setPadding(dp(3),dp(10),dp(3),dp(2));
    TextView chatButton=text("✎   Чат",15,Color.WHITE);chatButton.setTypeface(null,Typeface.BOLD);chatButton.setGravity(Gravity.CENTER);chatButton.setBackground(bg(Color.rgb(55,125,245),30));footer.addView(chatButton,new LinearLayout.LayoutParams(0,dp(50),1));chatButton.setOnClickListener(v->{sideDialog.dismiss();sideDialog=null;createNewChat();});
    TextView gear=text("⚙",24,FG);gear.setGravity(Gravity.CENTER);gear.setBackground(bg(CARD,40));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(dp(50),dp(50));gp.leftMargin=dp(10);footer.addView(gear,gp);gear.setOnClickListener(v->{sideDialog.dismiss();sideDialog=null;settings();});drawer.addView(footer);
    sideDialog=new Dialog(this);sideDialog.setContentView(drawer);Window w=sideDialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.START|Gravity.TOP);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams lp=w.getAttributes();lp.dimAmount=.38f;w.setAttributes(lp);}sideDialog.show();if(w!=null)w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*.84),-1);
  }
  void addSideItem(LinearLayout parent,String symbol,String label,Runnable action){LinearLayout item=row();item.setPadding(dp(10),dp(12),dp(8),dp(12));TextView ico=text(symbol,23,FG);ico.setGravity(Gravity.CENTER);item.addView(ico,new LinearLayout.LayoutParams(dp(40),dp(40)));TextView name=text(label,16,FG);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=dp(12);item.addView(name,p);ripple(item);parent.addView(item);item.setOnClickListener(v->action.run());}
  void addChatRow(LinearLayout parent,String id){String title=getPreferences(0).getString("title_"+id,"Новый чат");TextView item=text(title,15,FG);item.setMaxLines(1);item.setEllipsize(android.text.TextUtils.TruncateAt.END);item.setPadding(dp(12),dp(13),dp(8),dp(13));if(id.equals(currentChatId))item.setBackground(bg(CARD,12));parent.addView(item);item.setOnClickListener(v->loadChat(id));}
  void showChatSearch(){EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Поиск по чатам");new AlertDialog.Builder(this).setTitle("Найти чат").setView(search).setNegativeButton("Закрыть",null).setPositiveButton("Найти",(d,w)->{String q=search.getText().toString().toLowerCase();JSONArray ids;try{ids=new JSONArray(getPreferences(0).getString("chat_ids","[]"));}catch(Exception e){ids=new JSONArray();}java.util.ArrayList<String> labels=new java.util.ArrayList<>(),keys=new java.util.ArrayList<>();for(int i=ids.length()-1;i>=0;i--){String id=ids.optString(i);String title=getPreferences(0).getString("title_"+id,"Новый чат");if(title.toLowerCase().contains(q)){labels.add(title);keys.add(id);}}if(labels.isEmpty())Toast.makeText(this,"Чаты не найдены",Toast.LENGTH_SHORT).show();else new AlertDialog.Builder(this).setTitle("Результаты").setItems(labels.toArray(new String[0]),(dd,which)->loadChat(keys.get(which))).show();}).show();}

  void settings(){
    apiUrl=getPreferences(0).getString("url",apiUrl);apiKey=getPreferences(0).getString("key","");model=getPreferences(0).getString("model",model);
    LinearLayout form=col();form.setPadding(dp(18),dp(12),dp(18),dp(12));addSettingsCategory(form,"🎨","Внешний вид"); Button theme=new Button(this);theme.setText("Тема: "+themeLabel());decorateButton(theme);form.addView(theme);enterAnim(theme,0);theme.setOnClickListener(v->chooseTheme()); Button plugins=new Button(this);plugins.setText("Плагины и инструменты");decorateButton(plugins);form.addView(plugins);enterAnim(plugins,40);plugins.setOnClickListener(v->showPlugins());
    addSettingsCategory(form,"🔌","Подключение и модель");EditText url=field("API URL",apiUrl), key=field("API key",apiKey), mod=field("Model ID",model), temp=field("Temperature (0–2)",String.valueOf(temperature)), font=field("Размер текста чата (12–22)",String.valueOf(chatFont));key.setInputType(129);decorateField(url);decorateField(key);decorateField(mod);
    form.addView(url);form.addView(key);form.addView(mod); Button githubSetup=new Button(this);githubSetup.setText("Настроить плагин GitHub");decorateButton(githubSetup);form.addView(githubSetup);enterAnim(githubSetup,100);githubSetup.setOnClickListener(v->githubSettings()); Button modelList=new Button(this);modelList.setText("Загрузить модели с сайта поставщика");decorateButton(modelList);form.addView(modelList);enterAnim(modelList,140);modelList.setOnClickListener(v->fetchModels(url.getText().toString().trim(),key.getText().toString().trim(),mod));addSettingsCategory(form,"🧩","Интеграции");form.addView(temp);form.addView(font);addSettingsCategory(form,"✍️","Персонализация"); Button persona=new Button(this);persona.setText("Стиль ответа: "+personality);decorateButton(persona);form.addView(persona);enterAnim(persona,220);persona.setOnClickListener(v->choosePersonality()); addSettingsCategory(form,"💬","Управление чатом");Button exportChat=new Button(this);exportChat.setText("📤  Экспортировать чат в JSON");decorateButton(exportChat);form.addView(exportChat);enterAnim(exportChat,260);exportChat.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"pocket-codex-chat.json");startActivityForResult(i,42);});Button importChat=new Button(this);importChat.setText("📥  Импортировать чат из JSON");decorateButton(importChat);form.addView(importChat);enterAnim(importChat,300);importChat.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,43);});Button clear=new Button(this);clear.setText("🗑  Очистить историю чата");decorateButton(clear);form.addView(clear);enterAnim(clear,340);clear.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Удалить сохранённую историю этого чата?").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(dd,ww)->{conversation=new JSONArray();saveConversation();showHome();}).show());
    addSettingsCategory(form,"🛡️","Разрешения и фоновые задачи");Button access=new Button(this);access.setText("🛡️  Уровень доступа: "+accessModeLabel());decorateButton(access);form.addView(access);enterAnim(access,380);access.setOnClickListener(v->accessModes());
    Button androidAccess=new Button(this);androidAccess.setText("Открыть разрешения Android");decorateButton(androidAccess);form.addView(androidAccess);enterAnim(androidAccess,420);androidAccess.setOnClickListener(v->{try{startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception e){Toast.makeText(this,"Не удалось открыть настройки",Toast.LENGTH_SHORT).show();}}); Button bgMode=new Button(this);bgMode.setText("Запустить фоновый режим");decorateButton(bgMode);form.addView(bgMode);enterAnim(bgMode,460);bgMode.setOnClickListener(v->{try{Intent service=new Intent(this,BackgroundTaskService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(service);else startService(service);Toast.makeText(this,"Фоновый режим запущен",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Не удалось запустить: "+e.getMessage(),Toast.LENGTH_LONG).show();}});
    ScrollView settingsScroll=new ScrollView(this);settingsScroll.setFillViewport(false);settingsScroll.setBackground(bg(PANEL,24));settingsScroll.addView(form);new AlertDialog.Builder(this).setTitle("Настройки").setView(settingsScroll).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{apiUrl=url.getText().toString().trim();apiKey=key.getText().toString().trim();model=mod.getText().toString().trim();try{temperature=Math.max(0f,Math.min(2f,Float.parseFloat(temp.getText().toString().trim())));}catch(Exception ex){temperature=0.7f;}try{chatFont=Math.max(12,Math.min(22,Integer.parseInt(font.getText().toString().trim())));}catch(Exception ex){chatFont=14;}getPreferences(0).edit().putString("url",apiUrl).putString("key",apiKey).putString("model",model).putFloat("temperature",temperature).putInt("chat_font",chatFont).putString("personality",personality).apply();}).show();
  }
  void fetchModels(String endpoint,String token,EditText modelField){
    if(endpoint.trim().isEmpty()){Toast.makeText(this,"Сначала укажите API URL поставщика",Toast.LENGTH_LONG).show();return;}
    Toast.makeText(this,"Загружаю каталог моделей…",Toast.LENGTH_SHORT).show();
    pool.execute(()->{HttpURLConnection conn=null;try{
      String base=endpoint.replaceAll("/+$","");URL u=new URL(base+"/models");conn=(HttpURLConnection)u.openConnection();conn.setRequestMethod("GET");conn.setConnectTimeout(15000);conn.setReadTimeout(30000);if(!token.isEmpty())conn.setRequestProperty("Authorization","Bearer "+token);conn.setRequestProperty("Accept","application/json");
      int code=conn.getResponseCode();InputStream stream=code<400?conn.getInputStream():conn.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();stream.transferTo(out);String response=out.toString("UTF-8");if(code>=400)throw new Exception("HTTP "+code+" — "+response);
      JSONObject json=new JSONObject(response);JSONArray data=json.optJSONArray("data");if(data==null)throw new Exception("Ответ не содержит массив data. Проверьте совместимость API /models.");
      java.util.ArrayList<String> ids=new java.util.ArrayList<>();for(int i=0;i<data.length();i++){JSONObject item=data.optJSONObject(i);if(item!=null){String id=item.optString("id","").trim();if(!id.isEmpty()&&!ids.contains(id))ids.add(id);}}
      if(ids.isEmpty())throw new Exception("Поставщик вернул пустой список моделей.");
      runOnUiThread(()->{String[] opts=ids.toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Выберите модель поставщика").setItems(opts,(d,which)->modelField.setText(opts[which])).setNegativeButton("Закрыть",null).show();});
    }catch(Exception ex){String msg=ex.getMessage();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Не удалось загрузить модели").setMessage(msg+"\\n\\nНекоторые поставщики не поддерживают OpenAI-совместимый endpoint /models. Можно вписать model ID вручную.").setPositiveButton("ОК",null).show());}finally{if(conn!=null)conn.disconnect();}});
  }
  String themeLabel(){return themeMode.equals("system")?"Как в системе":(themeMode.equals("dark")?"Тёмная":"Светлая");}
  void chooseTheme(){String[] opts={"По системе","Тёмная","Светлая"};new AlertDialog.Builder(this).setTitle("Оформление").setSingleChoiceItems(opts,themeMode.equals("system")?0:(themeMode.equals("dark")?1:2),(d,w)->{themeMode=w==0?"system":(w==1?"dark":"light");getPreferences(0).edit().putString("theme",themeMode).apply();applyTheme();d.dismiss();showHome();}).setNegativeButton("Отмена",null).show();}
  void showPlugins(){LinearLayout box=col();box.setPadding(dp(18),dp(12),dp(18),dp(12));
String[] labels={"Встроенный браузер","Локальный терминал","Папка проекта","GitHub — репозитории"};
String[] keys={"plugin_browser","plugin_terminal","plugin_project","plugin_github"};
for(int i=0;i<labels.length;i++){final String k=keys[i];CheckBox cb=new CheckBox(this);cb.setText(labels[i]);cb.setTextColor(FG);cb.setChecked(getPreferences(0).getBoolean(k,i<3));box.addView(cb);cb.setOnCheckedChangeListener((button,checked)->getPreferences(0).edit().putBoolean(k,checked).apply());}
TextView desc=text("GitHub плагин позволяет получать список репозиториев вашего аккаунта через GitHub API. Для приватных репозиториев нужен Personal Access Token; вводите его только если доверяете приложению.",13,MUTED);desc.setPadding(dp(8),dp(12),dp(8),dp(8));box.addView(desc);
Button github=new Button(this);github.setText("Открыть GitHub репозитории");box.addView(github);github.setOnClickListener(v->{if(!getPreferences(0).getBoolean("plugin_github",false)){Toast.makeText(this,"Сначала включите GitHub плагин",Toast.LENGTH_LONG).show();return;}githubRepos();});
new AlertDialog.Builder(this).setTitle("Плагины и инструменты").setView(box).setPositiveButton("Браузер",(d,w)->{if(getPreferences(0).getBoolean("plugin_browser",true))startActivity(new Intent(this,BrowserActivity.class));}).setNeutralButton("Терминал",(d,w)->{if(getPreferences(0).getBoolean("plugin_terminal",true))startActivity(new Intent(this,TerminalActivity.class));}).setNegativeButton("Закрыть",null).show();}
void githubSettings(){EditText token=field("GitHub Personal Access Token",getPreferences(0).getString("github_token",""));token.setInputType(129);new AlertDialog.Builder(this).setTitle("GitHub plugin").setMessage("Токен необязателен для публичных репозиториев. Для приватных необходим токен с минимальными правами чтения репозиториев.").setView(token).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->getPreferences(0).edit().putString("github_token",token.getText().toString().trim()).putBoolean("plugin_github",true).apply()).show();}
void githubRepos(){String token=getPreferences(0).getString("github_token","");Toast.makeText(this,"Запрашиваю репозитории GitHub…",Toast.LENGTH_SHORT).show();pool.execute(()->{HttpURLConnection conn=null;try{URL u=new URL("https://api.github.com/user/repos?sort=updated&per_page=50");conn=(HttpURLConnection)u.openConnection();conn.setRequestMethod("GET");conn.setConnectTimeout(15000);conn.setReadTimeout(30000);conn.setRequestProperty("Accept","application/vnd.github+json");conn.setRequestProperty("User-Agent","Pocket-Codex-Android");if(!token.isEmpty())conn.setRequestProperty("Authorization","Bearer "+token);int code=conn.getResponseCode();InputStream in=code<400?conn.getInputStream():conn.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();in.transferTo(out);String body=out.toString("UTF-8");if(code>=400)throw new Exception("GitHub HTTP "+code+": "+body);JSONArray data=new JSONArray(body);java.util.ArrayList<String> names=new java.util.ArrayList<>();for(int i=0;i<data.length();i++){JSONObject item=data.optJSONObject(i);if(item!=null)names.add(item.optString("full_name")+"  "+(item.optBoolean("private")?"🔒":"🌐"));}if(names.isEmpty())names.add("Нет доступных репозиториев");String[] choices=names.toArray(new String[0]);runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Репозитории GitHub").setItems(choices,(d,w)->{if(w<choices.length&&!choices[w].startsWith("Нет доступных")){String repo=choices[w].split("  ")[0];new AlertDialog.Builder(this).setTitle(repo).setMessage("Репозиторий найден. Для операций с файлами и коммитами добавим отдельный интерфейс.").setPositiveButton("ОК",null).show();}}).setPositiveButton("Закрыть",null).show());}catch(Exception e){String msg=e.getMessage();runOnUiThread(()->new AlertDialog.Builder(this).setTitle("GitHub plugin error").setMessage(msg).setPositiveButton("ОК",null).show());}finally{if(conn!=null)conn.disconnect();}});}
  String accessModeLabel(){String m=ConsentManager.getMode(this);if(ConsentManager.MODE_FULL.equals(m))return "Полный";if(ConsentManager.MODE_FULL_CONFIRM.equals(m))return "Полный с подтверждением";return "Ограниченный";}
  void accessModes(){
    String[] choices={"🔐  Запрашивать разрешение","🛡️  Подтверждать за меня","⚠️  Полный доступ"};
    String[] details={
      "Спрашивать разрешение перед каждым действием, которое выходит за рамки чата, выбранных файлов и встроенных инструментов.",
      "Можно разрешать типовые действия в рамках выбранного проекта. Для запуска приложений, изменения данных или действий вне проекта потребуется отдельное подтверждение.",
      "Режим без дополнительных подтверждений внутри доступных функций Pocket Codex. Системные разрешения Android, доступность, файловые и приватные данные приложение не может включить само — их нужно разрешить вручную в Android."
    };
    String mode=ConsentManager.getMode(this);int selected=ConsentManager.MODE_FULL.equals(mode)?2:(ConsentManager.MODE_FULL_CONFIRM.equals(mode)?1:0);
    new AlertDialog.Builder(this).setTitle("Режим доступа Codex").setSingleChoiceItems(choices,selected,(d,which)->{
      Runnable apply=()->{String value=which==2?ConsentManager.MODE_FULL:(which==1?ConsentManager.MODE_FULL_CONFIRM:ConsentManager.MODE_LIMITED);getPreferences(0).edit().putString("access_mode",value).apply();d.dismiss();Toast.makeText(this,"Выбран режим: "+choices[which],Toast.LENGTH_LONG).show();};
      if(which==2)ConsentManager.confirm(this,"Включить полный режим?","Это не снимает системные ограничения Android и не предоставляет автоматический доступ ко всем приложениям. Будут доступны только реализованные функции.",apply);
      else if(which==1)ConsentManager.confirm(this,"Включить режим подтверждения?","Действия с внешними приложениями или изменением данных должны запрашивать подтверждение.",apply);
      else apply.run();
    }).setNegativeButton("Отмена",null).show();
  }
  void choosePersonality(){String[] choices={"Практичный помощник по разработке","Кратко и по делу","Подробный объясняющий наставник","Творческий помощник"};new AlertDialog.Builder(this).setTitle("Стиль ответов").setItems(choices,(d,which)->{personality=choices[which];getPreferences(0).edit().putString("personality",personality).apply();Toast.makeText(this,"Стиль: "+personality,Toast.LENGTH_SHORT).show();}).show();}
  void addSettingsCategory(LinearLayout form,String icon,String title){LinearLayout row=row();row.setPadding(dp(4),dp(14),dp(4),dp(8));TextView badge=text(icon,20,GREEN);badge.setGravity(Gravity.CENTER);row.addView(badge,new LinearLayout.LayoutParams(dp(36),dp(36)));TextView label=text(title,16,FG);label.setTypeface(null,Typeface.BOLD);label.setPadding(dp(8),0,0,0);row.addView(label);form.addView(row);}
  void decorateField(EditText e){e.setTextColor(FG);e.setHintTextColor(MUTED);e.setTextSize(15);e.setPadding(dp(14),dp(12),dp(14),dp(12));e.setBackground(bg(CARD,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(4),0,dp(8));e.setLayoutParams(p);}
  EditText field(String hint,String value){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);e.setTextColor(FG);e.setHintTextColor(MUTED);return e;}
  void pickFolder(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);startActivityForResult(i,41);}
  protected void onActivityResult(int r,int c,Intent d){
    super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null)return;
    if(r==41){folder=d.getData();getContentResolver().takePersistableUriPermission(folder,d.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));getPreferences(0).edit().putString("project_tree_uri",folder.toString()).apply();if(projectLabel!=null)projectLabel.setText("  Папка подключена");Toast.makeText(this,"Папка проекта подключена. Теперь Codex может создавать и редактировать файлы в ней.",Toast.LENGTH_LONG).show();}
    else if(r==42){try(OutputStream os=getContentResolver().openOutputStream(d.getData())){os.write(conversation.toString(2).getBytes("UTF-8"));Toast.makeText(this,"Чат экспортирован",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Экспорт: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
    else if(r==43){try(InputStream is=getContentResolver().openInputStream(d.getData())){ByteArrayOutputStream out=new ByteArrayOutputStream();is.transferTo(out);JSONArray imported=new JSONArray(out.toString("UTF-8"));conversation=imported;saveConversation();showHome();Toast.makeText(this,"Чат импортирован",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Неверный JSON чата: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
    else if(r==44){if(d.getData()!=null)handleImageUri(d.getData());}
    else if(r==45){handleCameraResult(d);}
    else if(r==46){if(d.getData()!=null)handleFileUri(d.getData());}
  }

  void addMessage(String who,String body){
    boolean user="Вы".equals(who);LinearLayout line=row();line.setGravity(user?Gravity.RIGHT:Gravity.LEFT);line.setPadding(0,dp(5),0,dp(5));
    if(!user){TextView avatar=text("✦",16,Color.WHITE);avatar.setGravity(Gravity.CENTER);avatar.setBackground(bg(Color.rgb(25,145,105),30));line.addView(avatar,new LinearLayout.LayoutParams(dp(30),dp(30))); }
    TextView t=text(body,chatFont,FG);t.setLineSpacing(dp(3),1f);t.setPadding(dp(14),dp(11),dp(14),dp(11));
    if(user){t.setBackground(bg(CARD,20));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.leftMargin=dp(48);line.addView(t,p);}
    else{LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=dp(10);p.rightMargin=dp(8);line.addView(t,p);}
    chat.addView(line,new LinearLayout.LayoutParams(-1,-2));enterAnim(line,20);
  }

  void saveConversation(){getPreferences(0).edit().putString("conversation_"+currentChatId,conversation.toString()).putString("conversation",conversation.toString()).apply();if(conversation.length()>0){try{JSONArray ids=new JSONArray(getPreferences(0).getString("chat_ids","[]"));boolean exists=false;for(int ix=0;ix<ids.length();ix++)if(currentChatId.equals(ids.optString(ix)))exists=true;if(!exists)ids.put(currentChatId);getPreferences(0).edit().putString("chat_ids",ids.toString()).apply();}catch(Exception ignored){}String title="Новый чат";for(int i=0;i<conversation.length();i++){JSONObject item=conversation.optJSONObject(i);if(item!=null&&"user".equals(item.optString("role"))){title=item.optString("content","Новый чат");break;}}if(title.length()>38)title=title.substring(0,38)+"…";getPreferences(0).edit().putString("title_"+currentChatId,title).apply();}}
  JSONArray copyConversation(){try{return new JSONArray(conversation.toString());}catch(Exception e){return new JSONArray();}}
  void sendPrompt(){
    String q=prompt.getText().toString().trim();if(q.isEmpty()&&pendingImageData.isEmpty()&&pendingFileContent.isEmpty())return;
    prompt.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(prompt.getWindowToken(),0);
    String visible=q;if(!pendingFileName.isEmpty())visible=(visible.isEmpty()?"":visible+"\n")+"📎 "+pendingFileName;addMessage("Вы",visible);
    try{
      JSONObject user=new JSONObject();user.put("role","user");user.put("display_text",visible);
      if(!pendingImageData.isEmpty()){JSONArray parts=new JSONArray();if(!q.isEmpty()){JSONObject txt=new JSONObject();txt.put("type","text");txt.put("text",q);parts.put(txt);}JSONObject image=new JSONObject();image.put("type","image_url");JSONObject imageUrl=new JSONObject();imageUrl.put("url",pendingImageData);image.put("image_url",imageUrl);parts.put(image);user.put("content",parts);}
      else {String content=q;if(!pendingFileContent.isEmpty())content+=(content.isEmpty()?"":"\n\n")+"Содержимое вложенного файла ("+pendingFileName+"):\n"+pendingFileContent;user.put("content",content);}
      conversation.put(user);saveConversation();
    }catch(Exception e){Toast.makeText(this,"Не удалось сохранить сообщение: "+e.getMessage(),Toast.LENGTH_LONG).show();return;}
    onImageSentClear();
    if(apiKey.isEmpty()){String msg="Открой настройки и укажи API URL, ключ и модель.";JSONObject a=new JSONObject();try{a.put("role","assistant");a.put("content",msg);conversation.put(a);saveConversation();}catch(Exception ignored){}addMessage("Pocket Codex",msg);return;}
    TextView loading=text("Думаю…",14,MUTED);chat.addView(loading);JSONArray snapshot=copyConversation();pool.execute(()->{String answer=callApi(snapshot);runOnUiThread(()->{if(isFinishing())return;chat.removeView(loading);addMessage("Pocket Codex",answer);try{JSONObject assistant=new JSONObject();assistant.put("role","assistant");assistant.put("content",answer);conversation.put(assistant);saveConversation();}catch(Exception ignored){}});});
  }
  String callApi(JSONArray a){
    HttpURLConnection c=null;
    try{
      JSONArray contextual=new JSONArray();
      JSONObject sys=new JSONObject();sys.put("role","system");
      String projectInstructions=folder==null?"Папка проекта не подключена. Если пользователь просит работать с файлами, попроси его нажать + → Папка проекта и выбрать нужную директорию.":"У пользователя выбрана папка проекта Android SAF: "+folder+". Тебе доступны инструменты list_project_files, read_project_file, create_project_file, edit_project_file, create_project_folder. Используй инструменты реально для файловых запросов, а не только описывай команды. Пути относительны к выбранной папке. Не изменяй файлы вне неё. Для создания файла сначала при необходимости проверь каталог инструментом list_project_files.";
      sys.put("content",personality+"; отвечай ясно и безопасно. "+projectInstructions);contextual.put(sys);
      for(int i=0;i<a.length();i++){JSONObject item=a.optJSONObject(i);if(item!=null){JSONObject copy=new JSONObject(item.toString());copy.remove("display_text");contextual.put(copy);}}
      JSONArray tools=projectTools();
      for(int round=0;round<5;round++){
        c=(HttpURLConnection)new URL(apiUrl.replaceAll("/+$","")+"/chat/completions").openConnection();
        c.setRequestMethod("POST");c.setConnectTimeout(20000);c.setReadTimeout(90000);c.setDoOutput(true);c.setRequestProperty("Authorization","Bearer "+apiKey);c.setRequestProperty("Content-Type","application/json");
        JSONObject payload=new JSONObject();payload.put("model",model);payload.put("messages",contextual);payload.put("tools",tools);payload.put("tool_choice","auto");
        if(!"none".equals(reasoningEffort))payload.put("reasoning_effort",reasoningEffort);else payload.put("temperature",temperature);
        try(OutputStream os=c.getOutputStream()){os.write(payload.toString().getBytes("UTF-8"));}
        int code=c.getResponseCode();InputStream in=code<400?c.getInputStream():c.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();in.transferTo(out);String raw=out.toString("UTF-8");JSONObject result=new JSONObject(raw);
        if(code>=400){String error=result.optJSONObject("error")!=null?result.optJSONObject("error").optString("message",result.toString()):result.toString();if(!"none".equals(reasoningEffort))error+="\nПроверь, поддерживает ли модель reasoning_effort.";return "API "+code+": "+error;}
        JSONObject message=result.getJSONArray("choices").getJSONObject(0).getJSONObject("message");JSONArray calls=message.optJSONArray("tool_calls");
        if(calls==null||calls.length()==0)return message.optString("content","Пустой ответ");
        contextual.put(message);
        for(int k=0;k<calls.length();k++){
          JSONObject call=calls.getJSONObject(k);String id=call.optString("id");JSONObject fn=call.optJSONObject("function");String name=fn==null?"":fn.optString("name");JSONObject args;
          try{args=new JSONObject(fn==null?"{}":fn.optString("arguments","{}"));}catch(Exception ex){args=new JSONObject();}
          String outputText;try{outputText=executeProjectTool(name,args);}catch(Exception ex){outputText="Ошибка инструмента: "+ex.getMessage();}
          JSONObject toolMessage=new JSONObject();toolMessage.put("role","tool");toolMessage.put("tool_call_id",id);toolMessage.put("content",outputText);contextual.put(toolMessage);
        }
        c.disconnect();c=null;
      }
      return "Выполнил несколько файловых операций, но модель не завершила ответ. Напиши, если нужно продолжить.";
    }catch(Exception e){return "Ошибка соединения или инструмента: "+e.getMessage();}
    finally{if(c!=null)c.disconnect();}
  }
  JSONArray projectTools() throws Exception{
    JSONArray arr=new JSONArray();
    arr.put(toolSpec("list_project_files","Показать файлы и папки в относительном каталоге проекта. Пустой path означает корень.",new String[]{"path"}));
    arr.put(toolSpec("read_project_file","Прочитать текстовый файл внутри папки проекта.",new String[]{"path"}));
    arr.put(toolSpec("create_project_file","Создать новый текстовый файл или перезаписать файл внутри папки проекта. Перед этим проверяй каталог, если это важно.",new String[]{"path","content"}));
    arr.put(toolSpec("edit_project_file","Точечно изменить существующий файл: замени точное уникальное old_string на new_string. Сначала прочитай файл. Если совпадение не уникально, операция откажется.",new String[]{"path","old_string","new_string"}));
    arr.put(toolSpec("create_project_folder","Создать каталог внутри папки проекта.",new String[]{"path"}));
    return arr;
  }
  JSONObject toolSpec(String name,String description,String[] required)throws Exception{
    JSONObject fn=new JSONObject();fn.put("name",name);fn.put("description",description);JSONObject params=new JSONObject();params.put("type","object");JSONObject props=new JSONObject();props.put("path",new JSONObject().put("type","string").put("description","Relative path inside selected project folder"));
    if(name.equals("create_project_file"))props.put("content",new JSONObject().put("type","string").put("description","Full text contents of file"));\n    if(name.equals("edit_project_file")){props.put("old_string",new JSONObject().put("type","string").put("description","Exact unique text to find"));props.put("new_string",new JSONObject().put("type","string").put("description","Replacement text"));}
    params.put("properties",props);JSONArray req=new JSONArray();for(String r:required)req.put(r);params.put("required",req);params.put("additionalProperties",false);fn.put("parameters",params);return new JSONObject().put("type","function").put("function",fn);
  }
  String executeProjectTool(String name,JSONObject args)throws Exception{
    if(folder==null)return "Папка проекта не подключена. Попроси пользователя выбрать её через + → Папка проекта.";
    String path=args.optString("path","");if(path.startsWith("/")||path.contains("\\")||path.matches("(^|/)\\.\\.( /|$)")||path.equals(".."))throw new Exception("Недопустимый относительный путь.");
    if(name.equals("list_project_files"))return projectList(path);
    if(name.equals("read_project_file"))return projectRead(path);
    if(name.equals("create_project_file"))return projectWrite(path,args.optString("content",""),false);
    if(name.equals("edit_project_file"))return editProjectFile(path,args.optString("old_string",""),args.optString("new_string",""));
    if(name.equals("create_project_folder"))return projectMkdir(path);
    return "Неизвестный инструмент.";
  }
  String projectList(String path)throws Exception{
    Uri parent=projectResolve(path,true);String docId=DocumentsContract.getDocumentId(parent);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(folder,docId);
    StringBuilder out=new StringBuilder();try(android.database.Cursor cur=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null)){if(cur!=null)while(cur.moveToNext()){String name=cur.getString(1);String type=cur.getString(2);out.append(name).append(type.equals(DocumentsContract.Document.MIME_TYPE_DIR)?"/":"").append("\n");}}
    return out.length()==0?"Каталог пуст.":out.toString();
  }
  Uri projectResolve(String path,boolean directory)throws Exception{
    Uri tree=folder;String treeId=DocumentsContract.getTreeDocumentId(tree);Uri current=DocumentsContract.buildDocumentUriUsingTree(tree,treeId);if(path==null||path.trim().isEmpty())return current;
    String[] segments=path.split("/");for(int i=0;i<segments.length;i++){String seg=segments[i];if(seg.isEmpty()||seg.equals(".")||seg.equals(".."))throw new Exception("Недопустимый сегмент пути.");String foundId=null;Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getDocumentId(current));try(android.database.Cursor cur=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){if(cur!=null)while(cur.moveToNext())if(seg.equals(cur.getString(1))){foundId=cur.getString(0);break;}}
      if(foundId==null)throw new FileNotFoundException("Не найден элемент: "+seg);current=DocumentsContract.buildDocumentUriUsingTree(tree,foundId);}
    return current;
  }
  String projectRead(String path)throws Exception{
    Uri doc=projectResolve(path,false);StringBuilder b=new StringBuilder();try(InputStream in=getContentResolver().openInputStream(doc);BufferedReader reader=new BufferedReader(new InputStreamReader(in,"UTF-8"))){String line;int lines=0;while((line=reader.readLine())!=null&&lines++<4000){if(b.length()>150000)throw new Exception("Файл превышает лимит чтения 150 КБ.");b.append(line).append("\n");}}return b.toString();
  }
  String projectWrite(String path,String content,boolean requireExisting)throws Exception{
    if(path.trim().isEmpty())throw new Exception("Путь пустой.");String[] parts=path.split("/");String fileName=parts[parts.length-1];if(fileName.equals(".")||fileName.equals("..")||fileName.isEmpty())throw new Exception("Недопустимое имя файла.");
    String parentPath=parts.length>1?android.text.TextUtils.join("/",java.util.Arrays.copyOf(parts,parts.length-1)):"";Uri parent=projectResolve(parentPath,true);Uri existing=null;Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(folder,DocumentsContract.getDocumentId(parent));try(android.database.Cursor cur=getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){if(cur!=null)while(cur.moveToNext())if(fileName.equals(cur.getString(1))){existing=DocumentsContract.buildDocumentUriUsingTree(folder,cur.getString(0));break;}}
    if(requireExisting&&existing==null)throw new FileNotFoundException("Файл не найден для редактирования: "+path);
    Uri target=existing;if(target==null)target=DocumentsContract.createDocument(getContentResolver(),parent,"text/plain",fileName);if(target==null)throw new Exception("Android файловый провайдер не создал документ.");
    try(OutputStream os=getContentResolver().openOutputStream(target,"wt")){if(os==null)throw new Exception("Не удалось открыть файл для записи.");os.write(content.getBytes("UTF-8"));}
    return "Готово: "+path+" ("+content.length()+" символов записано).";
  }
  String editProjectFile(String path,String oldText,String newText)throws Exception{\n    if(oldText.isEmpty())throw new Exception("old_string не может быть пустым.");\n    String current=projectRead(path);int first=current.indexOf(oldText);if(first<0)throw new Exception("old_string не найден. Прочитай актуальный файл и повтори.");\n    if(current.indexOf(oldText,first+oldText.length())>=0)throw new Exception("old_string встречается несколько раз. Уточни фрагмент, чтобы редактирование было однозначным.");\n    return projectWrite(path,current.substring(0,first)+newText+current.substring(first+oldText.length()),true);\n  }\n  String projectMkdir(String path)throws Exception{
    if(path.trim().isEmpty())throw new Exception("Путь пустой.");String[] parts=path.split("/");String name=parts[parts.length-1];String parentPath=parts.length>1?android.text.TextUtils.join("/",java.util.Arrays.copyOf(parts,parts.length-1)):"";Uri parent=projectResolve(parentPath,true);Uri made=DocumentsContract.createDocument(getContentResolver(),parent,DocumentsContract.Document.MIME_TYPE_DIR,name);return made==null?"Android не создал каталог.":"Каталог создан: "+path;
  }
}
