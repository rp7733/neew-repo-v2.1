package com.dyna.autoscroll;

import android.accessibilityservice.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.hardware.HardwareBuffer;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;

public class ScrollService extends AccessibilityService {
    static ScrollService instance;
    final Handler h=new Handler(Looper.getMainLooper());
    final LoopDetector detector=new LoopDetector();
    final AutoBar auto=new AutoBar();
    WindowManager wm; LinearLayout controls, details; Button toggle; TextView progress,status; ProgressBar bar; SeekBar duration;
    WindowManager.LayoutParams panel;
    boolean running,busy,swiping,disposed,panelClosed; int generation,swipes;
    int screenW,screenH; long resumeAt;
    String targetPackage=""; Rect targetBounds; int targetId=-1;
    static final class Target { String pkg; Rect bounds; int id; Target(String p,Rect b,int i){pkg=p;bounds=b;id=i;} }
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    int[] screen(){DisplayMetrics m=new DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(m);return new int[]{m.widthPixels,m.heightPixels};}
    TextView text(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(12);return t;}
    GradientDrawable rounded(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    Button button(LinearLayout parent,String s,Runnable cb){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setTextSize(12);b.setAllCaps(false);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(6),0,dp(6),0);b.setBackground(rounded(0xff334155,8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(36));p.topMargin=dp(5);parent.addView(b,p);b.setOnClickListener(v->cb.run());return b;}
    void setMainVisible(boolean visible){if(controls!=null&&!swiping)controls.setVisibility(visible||panelClosed?View.GONE:View.VISIBLE);}
    void closePanel(){panelClosed=true;stop("Closed");if(controls!=null)controls.setVisibility(View.GONE);}
    void reopenPanel(){panelClosed=false;setMainVisible(MainActivity.visible);}
    void tintSeek(SeekBar s){s.setProgressTintList(ColorStateList.valueOf(0xff60a5fa));s.setThumbTintList(ColorStateList.valueOf(0xff60a5fa));}
    @Override public void onServiceConnected(){
        if(controls!=null)return; instance=this; disposed=false;wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        controls=new LinearLayout(this);controls.setOrientation(1);controls.setPadding(dp(12),dp(10),dp(12),dp(10));controls.setBackground(rounded(0xf4172536,16));controls.setElevation(dp(5));
        TextView handle=text("Auto Scroller V3.1   ↕");handle.setTextSize(15);handle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);handle.setPadding(0,0,0,dp(10));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);controls.addView(header);
        header.addView(handle,new LinearLayout.LayoutParams(0,-2,1));
        Button close=new Button(this);close.setText("×");close.setTextSize(24);close.setTextColor(Color.WHITE);close.setContentDescription("Close floating controls and stop tracking");close.setPadding(0,0,0,0);close.setMinWidth(0);close.setMinimumWidth(0);close.setMinHeight(0);close.setMinimumHeight(0);close.setBackground(rounded(0xff7f1d1d,8));header.addView(close,new LinearLayout.LayoutParams(dp(40),dp(40)));close.setOnClickListener(v->closePanel());
        progress=text("Live Progress: —\nSwipes: 0");progress.setTextSize(15);progress.setTypeface(Typeface.DEFAULT,Typeface.BOLD);controls.addView(progress);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgressTintList(ColorStateList.valueOf(0xff4ade80));bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff475569));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(10));bp.topMargin=dp(5);bp.bottomMargin=dp(5);controls.addView(bar,bp);
        status=text("Open video, then Start (Auto Detect)");status.setTextColor(0xffcbd5e1);controls.addView(status);
        toggle=button(controls,"▶ Start (Auto Detect)",()->{if(running)stop("Paused");else start();});toggle.setBackground(rounded(0xff15803d,8));
        button(controls,"↑ Test Swipe",()->{stop("Testing swipe");sendSwipe(true);});
        details=new LinearLayout(this);details.setOrientation(1);controls.addView(details);
        button(details,"Re-detect bar",()->{if(running){auto.reset();detector.reset();showProgress(Double.NaN);message("Searching progress bar…");}else start();});
        TextView d=text("Swipe duration: 320 ms");d.setPadding(0,dp(9),0,0);details.addView(d);duration=new SeekBar(this);duration.setMax(700);duration.setProgress(220);tintSeek(duration);details.addView(duration);duration.setOnSeekBarChangeListener(listener(()->d.setText("Swipe duration: "+(100+duration.getProgress())+" ms")));
        button(controls,"Options / collapse",()->details.setVisibility(details.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
        panel=new WindowManager.LayoutParams(dp(210),-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        panel.gravity=Gravity.TOP|Gravity.LEFT;panel.x=dp(8);panel.y=dp(48);wm.addView(controls,panel);setMainVisible(MainActivity.visible);
        handle.setOnTouchListener(new View.OnTouchListener(){float x,y;int px,py;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==0){x=e.getRawX();y=e.getRawY();px=panel.x;py=panel.y;return true;}if(e.getAction()==2){int[] s=screen();panel.x=Math.max(0,Math.min(s[0]-controls.getWidth(),px+(int)(e.getRawX()-x)));panel.y=Math.max(0,Math.min(s[1]-controls.getHeight(),py+(int)(e.getRawY()-y)));wm.updateViewLayout(controls,panel);return true;}return true;}});
    }
    SeekBar.OnSeekBarChangeListener listener(Runnable cb){return new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){cb.run();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}};}
    Target active(){
        for(AccessibilityWindowInfo w:getWindows()){
            if(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION || (!w.isActive()&&!w.isFocused()))continue;
            AccessibilityNodeInfo root=w.getRoot();if(root==null)continue;
            CharSequence p=root.getPackageName();String pkg=p==null?"":p.toString();root.recycle();
            if(pkg.isEmpty()||pkg.equals(getPackageName())||pkg.equals("com.android.settings")||pkg.equals("com.android.systemui"))return null;
            Rect r=new Rect();w.getBoundsInScreen(r);return new Target(pkg,r,w.getId());
        }return null;
    }
    boolean sameTarget(){Target t=active();int[] s=screen();return t!=null&&t.pkg.equals(targetPackage)&&t.id==targetId&&t.bounds.equals(targetBounds)&&s[0]==screenW&&s[1]==screenH;}
    @Override public void onAccessibilityEvent(AccessibilityEvent e){if(running&&!swiping&&(e.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)){Target t=active();if(t!=null&&!t.pkg.equals(targetPackage))stop("App changed. Tap Start again.");}}
    @Override public void onInterrupt(){stop("Interrupted");}
    void message(String s){if(status!=null)status.setText(s);}
    void showProgress(double p){int n=Double.isFinite(p)?(int)Math.round(p*100):-1;progress.setText("Live Progress: "+(n<0?"—":n+"%")+"\nSwipes: "+swipes);bar.setProgress(Math.max(0,n));}
    void stop(String s){running=false;generation++;detector.reset();auto.reset();h.removeCallbacks(tick);if(toggle!=null)toggle.setText("▶ Start (Auto Detect)");message(s);}
    boolean bindTarget(){Target t=active();if(t==null){message("Open video app first");return false;}targetPackage=t.pkg;targetBounds=new Rect(t.bounds);targetId=t.id;int[] s=screen();screenW=s[0];screenH=s[1];return true;}
    void start(){if(swiping||panelClosed||MainActivity.visible)return;if(!bindTarget())return;running=true;generation++;auto.reset();detector.reset();showProgress(Double.NaN);toggle.setText("Ⅱ Pause");details.setVisibility(View.GONE);message("Searching progress bar…");h.removeCallbacks(tick);h.post(tick);}
    final Runnable tick=new Runnable(){public void run(){if(!running)return;if(!swiping&&SystemClock.elapsedRealtime()>=resumeAt){if(!sameTarget()){stop("Window changed. Tap Start again.");return;}if(!busy)capture();}h.postDelayed(this,440);}};
    void capture(){
        if(busy)return;busy=true;final int g=generation;
        takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
            @Override public void onFailure(int code){busy=false;if(disposed||g!=generation)return;if(code!=ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT)stop("Screen capture unavailable: "+code);}
            @Override public void onSuccess(ScreenshotResult result){busy=false;HardwareBuffer buffer=result.getHardwareBuffer();Bitmap hw=null,b=null,small=null;try{
                if(disposed||g!=generation||!running||swiping)return;if(!sameTarget()){stop("Window changed. Tap Start again.");return;}
                hw=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());if(hw==null)throw new IllegalStateException("No screenshot");b=hw.copy(Bitmap.Config.ARGB_8888,false);if(b==null||b.getWidth()!=screenW||b.getHeight()!=screenH)throw new IllegalStateException("Screen size changed");
                // Keep vertical resolution high enough for thin bars; horizontal scan is downsampled only.
                int w=Math.min(540,screenW), hh=screenH;small=Bitmap.createScaledBitmap(b,w,hh,false);int[] pix=new int[w*hh];small.getPixels(pix,0,w,0,0,w,hh);
                Rect r=new Rect(targetBounds);if(!r.intersect(0,0,screenW,screenH)){stop("Video area unavailable");return;}
                Rect o=panelRect();int l=Math.max(0,r.left*w/screenW),rr=Math.min(w,r.right*w/screenW),t=Math.max(0,r.top*hh/screenH),bb=Math.min(hh,r.bottom*hh/screenH);
                double p=auto.update(pix,w,hh,l,t,rr,bb,o.left*w/screenW,o.top*hh/screenH,(o.right*w+screenW-1)/screenW,(o.bottom*hh+screenH-1)/screenH);
                showProgress(p);if(!Double.isFinite(p)){detector.reset();message(auto.locked==null?"Searching • "+auto.candidateCount+" candidates • movement "+Math.round(auto.bestMovement)+" px":"Bar temporarily hidden");return;}
                message(auto.locked.inferred?"Tracking • estimated bar width":"Auto tracking video…");if(detector.update(p))sendSwipe(false);
            }catch(RuntimeException ex){stop("Capture error: "+ex.getMessage());}finally{if(small!=null&&small!=b)small.recycle();if(b!=null)b.recycle();if(hw!=null)hw.recycle();buffer.close();}}
        });
    }
    Rect panelRect(){int[] pos=new int[2];controls.getLocationOnScreen(pos);return new Rect(pos[0],pos[1],pos[0]+controls.getWidth(),pos[1]+controls.getHeight());}
    void sendSwipe(boolean test){
        if(swiping||panelClosed||MainActivity.visible||(!test&&!running))return;if(test&&!bindTarget())return;if(!sameTarget()){stop("Open video and try again");return;}
        Rect r=new Rect(targetBounds);if(!r.intersect(0,0,screenW,screenH)){stop("Video area unavailable");return;}
        int top=r.top+(int)(r.height()*.24),bottom=r.top+(int)(r.height()*.78);int x=r.centerX();
        // Hide controls so the synthetic touch reaches the selected app, not our overlay.
        swiping=true;controls.setVisibility(View.INVISIBLE);final int g=generation;final int sx=x,sy=bottom,ey=top;final long ms=100+duration.getProgress();message(test?"Testing swipe…":"Loop detected — swiping…");
        h.postDelayed(()->{if(disposed)return;if(g!=generation||!sameTarget()){finishSwipe(g,false,test,"Window changed before swipe");return;}
            Path path=new Path();path.moveTo(sx,sy);path.lineTo(sx,ey);
            boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,ms)).build(),new GestureResultCallback(){@Override public void onCompleted(GestureDescription d){finishSwipe(g,true,test,"Swipe delivered");}@Override public void onCancelled(GestureDescription d){finishSwipe(g,false,test,"Gesture cancelled. Try Test swipe.");}},h);
            if(!accepted)finishSwipe(g,false,test,"Gesture rejected. Check Accessibility.");
        },180);
    }
    void finishSwipe(int g,boolean success,boolean test,String msg){swiping=false;if(disposed)return;setMainVisible(MainActivity.visible);if(g!=generation)return;detector.reset();auto.reset();resumeAt=SystemClock.elapsedRealtime()+1800;if(success){swipes++;showProgress(Double.NaN);message(test?"Test swipe delivered":"Swipe delivered — check next video");}else stop(msg);if(running&&!sameTarget())stop("Window changed after swipe");}
    @Override public void onDestroy(){disposed=true;stop("Stopped");h.removeCallbacksAndMessages(null);if(controls!=null)wm.removeView(controls);instance=null;super.onDestroy();}
}
