package com.islet.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(Color.rgb(245,246,250)); getWindow().setNavigationBarColor(Color.rgb(245,246,250));
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(24), dp(42), dp(24), dp(24)); page.setBackgroundColor(Color.rgb(245,246,250));
        TextView title=text("Islet",32,Color.rgb(24,27,40)); title.setTypeface(null,Typeface.BOLD); page.addView(title);
        page.addView(text("Your little island, always within reach.",16,Color.rgb(102,106,122)));
        TextView pill=text("  ●  ISLET  ·  READY  ",14,Color.WHITE); pill.setGravity(Gravity.CENTER); pill.setPadding(dp(8),dp(18),dp(8),dp(18)); pill.setBackgroundColor(Color.rgb(20,22,30));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(64)); pp.topMargin=dp(32); page.addView(pill,pp);
        TextView heading=text("Get started",20,Color.rgb(24,27,40)); heading.setTypeface(null,Typeface.BOLD); LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.topMargin=dp(34); page.addView(heading,hp);
        page.addView(text("Enable display over other apps to show the floating island across your phone.",15,Color.rgb(102,106,122)));
        TextView action=text("Allow display over other apps  →",16,Color.rgb(93,95,239)); action.setPadding(0,dp(18),0,dp(18)); action.setOnClickListener(v -> { try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:"+getPackageName()))); } catch(Exception ignored) {} }); page.addView(action);
        TextView note=text("This first build sets up the app shell and overlay permission entry point. Live activities and pet controls are still to come.",13,Color.rgb(120,123,137)); LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2); np.topMargin=dp(16); page.addView(note,np);
        setContentView(page);
    }
}
