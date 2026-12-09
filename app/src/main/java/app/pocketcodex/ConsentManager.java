package app.pocketcodex;

import android.app.AlertDialog;
import android.app.Activity;
import android.content.SharedPreferences;

/** Permission modes are user-selected. High-impact operations must use confirm() before implementation. */
public final class ConsentManager {
  public static final String MODE_LIMITED="limited";
  public static final String MODE_FULL_CONFIRM="full_confirm";
  public static final String MODE_FULL="full";
  private ConsentManager(){}
  public static String getMode(Activity a){return a.getPreferences(0).getString("access_mode",MODE_LIMITED);}
  public static boolean isAllowed(Activity a,String capability){
    String mode=getMode(a);
    if(MODE_LIMITED.equals(mode))return "chat".equals(capability)||"browser".equals(capability)||"sandbox_terminal".equals(capability)||"picked_files".equals(capability);
    // These modes only permit capabilities already implemented by this app. They do not bypass Android grants.
    return "chat".equals(capability)||"browser".equals(capability)||"sandbox_terminal".equals(capability)||"picked_files".equals(capability)||"accessibility_observe".equals(capability);
  }
  public static void confirm(Activity a,String title,String details,Runnable approved){
    new AlertDialog.Builder(a).setTitle(title).setMessage(details+"\n\nЭто действие повлияет на телефон или данные. Продолжить?").setNegativeButton("Отмена",null).setPositiveButton("Разрешить один раз",(d,w)->{if(approved!=null)approved.run();}).show();
  }
}