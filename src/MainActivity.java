package dk.qlerup.githubwidget;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.view.Gravity;

public final class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView text = new TextView(this);
        text.setGravity(Gravity.CENTER);
        text.setTextColor(0xffeff6ff);
        text.setBackgroundColor(0xff0d1117);
        text.setTextSize(18);
        text.setText("GitHub Repos   ·   Select the widget in UltraBar Studio to connect. Tap to close.");
        text.setOnClickListener(v -> finish());
        setContentView(text);
    }
}
