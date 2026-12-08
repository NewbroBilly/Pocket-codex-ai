package app.pocketcodex;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
/** User enables this service manually in Android Settings. UI actions must be gated by per-action consent dialogs. */
public class PocketAccessibilityService extends AccessibilityService {
 @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* Observational hook only; no actions are performed yet. */ }
 @Override public void onInterrupt() {}
 @Override protected void onServiceConnected(){super.onServiceConnected();Toast.makeText(this,"Pocket Codex Accessibility включён пользователем",Toast.LENGTH_SHORT).show();}
}