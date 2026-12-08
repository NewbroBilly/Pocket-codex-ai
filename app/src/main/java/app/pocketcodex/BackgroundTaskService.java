package app.pocketcodex;
import android.app.*;
import android.content.*;
import android.os.*;
public class BackgroundTaskService extends Service {
 static final String CHANNEL="pc_background"; static final int NOTIFICATION=6401;
 public void onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(CHANNEL,"Pocket Codex фон",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
 public int onStartCommand(Intent intent,int flags,int id){if(intent!=null&&"STOP".equals(intent.getAction())){stopForeground(true);stopSelf();return START_NOT_STICKY;}Intent stop=new Intent(this,BackgroundTaskService.class);stop.setAction("STOP");PendingIntent pi=PendingIntent.getService(this,1,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);Notification n=b.setContentTitle("Pocket Codex активен").setContentText("Фоновый режим включён; задачи могут продолжаться при переключении приложений").setSmallIcon(android.R.drawable.stat_notify_sync).setOngoing(true).addAction(android.R.drawable.ic_media_pause,"Остановить",pi).build();startForeground(NOTIFICATION,n);return START_STICKY;}
 public IBinder onBind(Intent i){return null;}
}