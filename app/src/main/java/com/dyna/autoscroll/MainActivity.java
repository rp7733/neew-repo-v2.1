package com.dyna.autoscroll;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    static boolean visible;
    private LinearLayout root;
    private TextView connection;
    private static final int BG=0xff101923, CARD=0xff172536, WHITE=0xfff1f5f9, MUTED=0xffa9b8cb, GREEN=0xff15803d;
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    void add(LinearLayout parent,android.view.View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(v,p);}
    Button button(String label,int color,Runnable task){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(WHITE);b.setTextSize(15);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackgroundTintList(ColorStateList.valueOf(color));b.setMinHeight(dp(50));b.setOnClickListener(v->task.run());return b;}
    LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(16),dp(16),dp(16),dp(16));c.setBackground(bg(CARD,16));return c;}
    @Override public void onCreate(Bundle b){super.onCreate(b);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(24),dp(20),dp(24));scroll.addView(root);setContentView(scroll);
        TextView version=text("VERSION 3.1  •  ANDROID 11+",12,0xff86efac,true);add(root,version,0);
        add(root,text("Smart Auto\nScroller",32,WHITE,true),8);
        add(root,text("Automatically find the video progress bar. Swipe when it loops.",15,MUTED,false),8);
        LinearLayout setup=card();add(root,setup,24);
        add(setup,text("Accessibility connection",17,WHITE,true),0);
        connection=text("Checking…",14,MUTED,false);add(setup,connection,8);
        add(setup,button("Enable accessibility",GREEN,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))),12);
        add(setup,button("Open floating controls",0xff334155,()->{if(ScrollService.instance==null){Toast.makeText(this,"Enable Smart Auto Scroller first",Toast.LENGTH_LONG).show();startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));return;}ScrollService.instance.reopenPanel();Intent home=new Intent(Intent.ACTION_MAIN);home.addCategory(Intent.CATEGORY_HOME);home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(home);}),4);
        add(setup,button("Stop tracking",0xff334155,()->{if(ScrollService.instance!=null)ScrollService.instance.stop("Paused");Toast.makeText(this,"Tracking stopped",Toast.LENGTH_SHORT).show();}),4);
        LinearLayout guide=card();add(root,guide,16);
        add(guide,text("How to use",19,WHITE,true),0);
        add(guide,text("1   Open a Reel or Short.\n\n2   Tap Test Swipe (optional). No line selection is needed.\n\n3   Tap Start (Auto Detect). Wait until the bar advances a few pixels; long videos may need more time.\n\n4   The panel shows live progress when a moving bar is found.\n\n5   Tap × to stop and close the panel. Open this app and tap Open floating controls to restore it.",14,WHITE,false),12);
        add(root,text("Screenshots are processed on your device, not saved. Tracking requires a visible progress bar and permission to capture the screen.",12,MUTED,false),18);
    }
    @Override protected void onResume(){super.onResume();visible=true;boolean ready=ScrollService.instance!=null;if(connection!=null){connection.setText(ready?"● Connected — ready to use":"○ Not connected — enable permission");connection.setTextColor(ready?0xff86efac:MUTED);}if(ready){ScrollService.instance.stop("Paused");ScrollService.instance.setMainVisible(true);}}
    @Override protected void onPause(){visible=false;if(ScrollService.instance!=null)ScrollService.instance.setMainVisible(false);super.onPause();}
}
