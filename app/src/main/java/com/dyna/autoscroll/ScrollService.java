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
    WindowManager wm; LinearLayout controls, details; Button toggle; TextView progress,status; ProgressBar bar; SeekBar duration,tolerance;
    View selector; WindowManager.LayoutParams panel;
    boolean running,busy,calibrated,selecting,swiping,disposed; int generation,swipes;
    int left,right,row,screenW,screenH,filled,empty,invalid; long resumeAt;
    String targetPackage=""; Rect targetBounds; int targetId=-1;
    static final class Target { String pkg; Rect bounds; int id; Target(String p,Rect b,int i){pkg=p;bounds=b;id=i;} }
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    int[] screen(){DisplayMetrics m=new DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(m);return new int[]{m.widthPixels,m.heightPixels};}
    TextView text(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(12);return t;}
    GradientDrawable rounded(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    Button button(LinearLayout parent,String s,Runnable cb){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setTextSize(12);b.setAllCaps(false);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(6),0,dp(6),0);b.setBackground(rounded(0xff334155,8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(36));p.topMargin=dp(5);parent.addView(b,p);b.setOnClickListener(v->cb.run());return b;}
    void setMainVisible(boolean visible){if(controls!=null&&!selecting&&!swiping)controls.setVisibility(visible?View.GONE:View.VISIBLE);}
    void tintSeek(SeekBar s){s.setProgressTintList(ColorStateList.valueOf(0xff60a5fa));s.setThumbTintList(ColorStateList.valueOf(0xff60a5fa));}
    @Override public void onServiceConnected(){
        if(controls!=null)return; instance=this; disposed=false;wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        controls=new LinearLayout(this);controls.setOrientation(1);controls.setPadding(dp(12),dp(10),dp(12),dp(10));controls.setBackground(rounded(0xf4172536,16));controls.setElevation(dp(5));
        TextView handle=text("Auto Scroller V2.1   ↕");handle.setTextSize(15);handle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);handle.setPadding(0,0,0,dp(10));controls.addView(handle);
        progress=text("Live Progress: —\nSwipes: 0");progress.setTextSize(15);progress.setTypeface(Typeface.DEFAULT,Typeface.BOLD);controls.addView(progress);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgressTintList(ColorStateList.valueOf(0xff4ade80));bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff475569));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(10));bp.topMargin=dp(5);bp.bottomMargin=dp(5);controls.addView(bar,bp);
        status=text("Open video, then Set Progress Line");status.setTextColor(0xffcbd5e1);controls.addView(status);
        toggle=button(controls,"▶ Start",()->{if(running)stop("Paused");else start();});toggle.setBackground(rounded(0xff15803d,8));
        details=new LinearLayout(this);details.setOrientation(1);controls.addView(details);
        button(details,"Set Progress Line",this::select);
        button(details,"↑ Test Swipe",()->{stop("Testing swipe");sendSwipe(true);});
        TextView d=text("Swipe duration: 320 ms");d.setPadding(0,dp(9),0,0);details.addView(d);duration=new SeekBar(this);duration.setMax(700);duration.setProgress(220);tintSeek(duration);details.addView(duration);duration.setOnSeekBarChangeListener(listener(()->d.setText("Swipe duration: "+(100+duration.getProgress())+" ms")));
        TextView t=text("Color tolerance: 30");details.addView(t);tolerance=new SeekBar(this);tolerance.setMax(55);tolerance.setProgress(25);tintSeek(tolerance);details.addView(tolerance);tolerance.setOnSeekBarChangeListener(listener(()->{t.setText("Color tolerance: "+(5+tolerance.getProgress()));detector.reset();}));
        button(controls,"Options / collapse",()->details.setVisibility(details.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
        panel=new WindowManager.LayoutParams(dp(238),-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        panel.gravity=Gravity.TOP|Gravity.LEFT;panel.x=dp(8);panel.y=dp(100);wm.addView(controls,panel);setMainVisible(MainActivity.visible);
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
    @Override public void onAccessibilityEvent(AccessibilityEvent e){if(running&&!swiping&&!sameTarget())stop("Window changed. Set line again.");}
    @Override public void onInterrupt(){stop("Interrupted");}
    void message(String s){if(status!=null)status.setText(s);}
    void showProgress(double p){int n=Double.isFinite(p)?(int)Math.round(p*100):-1;progress.setText("Live Progress: "+(n<0?"—":n+"%")+"\nSwipes: "+swipes);bar.setProgress(Math.max(0,n));}
    void stop(String s){running=false;generation++;detector.reset();h.removeCallbacks(tick);if(toggle!=null)toggle.setText("▶ Start");message(s);}
    void start(){if(selecting||swiping)return;if(!calibrated){select();return;}if(!sameTarget()){message("Window changed. Set line again.");return;}running=true;generation++;invalid=0;detector.reset();toggle.setText("Ⅱ Pause");details.setVisibility(View.GONE);message("Tracking video…");h.removeCallbacks(tick);h.post(tick);}
    void select(){
        if(selecting||swiping)return;stop("Select line");Target t=active();if(t==null){message("Open video app first");return;}
        calibrated=false;targetPackage=t.pkg;targetBounds=new Rect(t.bounds);targetId=t.id;int[] s=screen();screenW=s[0];screenH=s[1];selecting=true;controls.setVisibility(View.GONE);
        selector=new View(this){float ax,ay,bx,by;boolean dragging;Paint paint=new Paint(3);
            @Override protected void onDraw(Canvas c){super.onDraw(c);paint.setColor(0xd9222936);c.drawRect(0,0,getWidth(),dp(75),paint);paint.setColor(Color.WHITE);paint.setTextSize(dp(14));c.drawText("Drag across FULL progress line (left → right)",dp(10),dp(27),paint);c.drawText("Bar partly filled • tap here to cancel",dp(10),dp(51),paint);if(dragging){paint.setColor(0xff00e5ff);paint.setStrokeWidth(dp(2));c.drawLine(ax,ay,bx,by,paint);}}
            @Override public boolean onTouchEvent(MotionEvent e){switch(e.getAction()){case MotionEvent.ACTION_DOWN:ax=bx=e.getX();ay=by=e.getY();dragging=true;invalidate();return true;case MotionEvent.ACTION_MOVE:bx=e.getX();by=e.getY();invalidate();return true;case MotionEvent.ACTION_UP:int[] loc=new int[2];getLocationOnScreen(loc);int l=Math.round(loc[0]+Math.min(ax,e.getX())),r=Math.round(loc[0]+Math.max(ax,e.getX())),y=Math.round(loc[1]+(ay+e.getY())/2);boolean ok=r-l>=dp(45)&&Math.abs(ay-e.getY())<=dp(14)&&targetBounds.contains(l,y)&&targetBounds.contains(r,y)&&ay>dp(75);finishSelection(ok,l,r,y);return true;case MotionEvent.ACTION_CANCEL:finishSelection(false,0,0,0);return true;default:return true;}}
        };selector.setBackgroundColor(0x08000000);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);wm.addView(selector,p);
        final int g=generation;h.postDelayed(()->{if(selecting&&g==generation)finishSelection(false,0,0,0);},30000);
    }
    void finishSelection(boolean ok,int l,int r,int y){if(selector!=null){wm.removeView(selector);selector=null;}selecting=false;if(!ok){controls.setVisibility(View.VISIBLE);message("Cancelled. Drag horizontally across bar.");return;}left=l;right=r;row=y;final int g=generation;h.postDelayed(()->{if(disposed||g!=generation)return;if(!sameTarget()){controls.setVisibility(View.VISIBLE);message("Video window changed. Try again.");return;}capture(true);},500);}
    final Runnable tick=new Runnable(){public void run(){if(!running)return;if(!swiping&&SystemClock.elapsedRealtime()>=resumeAt){if(!sameTarget()){stop("Window changed. Set line again.");return;}if(!busy)capture(false);}h.postDelayed(this,480);}};
    int[] sampleRow(Bitmap b,int y){int n=Math.min(160,right-left+1);int[] a=new int[n];for(int i=0;i<n;i++){int x=left+(right-left)*i/(n-1);a[i]=b.getPixel(x,y);}return a;}
    void capture(boolean calibration){
        if(busy){if(calibration){controls.setVisibility(View.VISIBLE);message("Capture busy. Set line again.");}return;}busy=true;final int g=generation;
        takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
            @Override public void onFailure(int code){busy=false;if(disposed||g!=generation)return;if(calibration){controls.setVisibility(View.VISIBLE);message("Capture failed: "+code+". Try again.");}else if(code!=ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT){stop("Screen capture unavailable: "+code);} }
            @Override public void onSuccess(ScreenshotResult result){busy=false;HardwareBuffer buffer=result.getHardwareBuffer();Bitmap hw=null,b=null;try{
                if(disposed||g!=generation)return;if(!sameTarget()){stop("Window changed. Set line again.");return;}
                hw=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());if(hw==null)throw new IllegalStateException("No screenshot");b=hw.copy(Bitmap.Config.ARGB_8888,false);if(b==null||b.getWidth()!=screenW||b.getHeight()!=screenH||row<0||row>=b.getHeight()||left<0||right>=b.getWidth())throw new IllegalStateException("Screen size changed");
                if(calibration){calibrate(b);return;}if(!running||swiping)return;
                Rect panelRect=panelRect();if(panelRect.contains(left,row)||panelRect.contains(right,row)||(panelRect.top<=row&&panelRect.bottom>row&&panelRect.left<=right&&panelRect.right>=left)){stop("Move controls away from progress line");return;}
                double p=LoopDetector.measure(sampleRow(b,row),filled,empty,5+tolerance.getProgress());showProgress(p);
                if(!Double.isFinite(p)){detector.reset();if(++invalid>=2)message("Line not visible / recalibrate");return;}invalid=0;message("Tracking video…");if(detector.update(p))sendSwipe(false);
            }catch(RuntimeException ex){stop("Capture error: "+ex.getMessage());}finally{if(b!=null)b.recycle();if(hw!=null)hw.recycle();buffer.close();if(calibration&&!disposed&&controls!=null)setMainVisible(MainActivity.visible);}}
        });
    }
    void calibrate(Bitmap b){int best=-1,by=row,bf=0,be=0;double bp=Double.NaN;for(int y=Math.max(0,row-3);y<=Math.min(b.getHeight()-1,row+3);y++){
        int[] a=sampleRow(b,y);int k=Math.max(3,a.length/14);int f=LoopDetector.medianColor(a,0,k),e=LoopDetector.medianColor(a,a.length-k,a.length);int contrast=LoopDetector.distance(f,e);double p=LoopDetector.measure(a,f,e,5+tolerance.getProgress());if(contrast>best&&contrast>=12&&Double.isFinite(p)&&p>.09&&p<.91){best=contrast;by=y;bf=f;be=e;bp=p;}}
        if(best<0){message("Line unclear. Select while 20–80% filled.");return;}row=by;filled=bf;empty=be;calibrated=true;showProgress(bp);message("Ready. Test swipe or Start.");}
    Rect panelRect(){int[] pos=new int[2];controls.getLocationOnScreen(pos);return new Rect(pos[0],pos[1],pos[0]+controls.getWidth(),pos[1]+controls.getHeight());}
    void sendSwipe(boolean test){
        if(swiping||selecting||(!test&&!running))return;if(!calibrated||!sameTarget()){stop("Select video line first / window changed");return;}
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
    void finishSwipe(int g,boolean success,boolean test,String msg){swiping=false;if(disposed)return;setMainVisible(MainActivity.visible);if(g!=generation)return;detector.reset();resumeAt=SystemClock.elapsedRealtime()+1800;if(success){swipes++;showProgress(Double.NaN);message(test?"Test swipe delivered":"Swipe delivered — check next video");}else stop(msg);if(running&&!sameTarget())stop("Window changed after swipe");}
    @Override public void onDestroy(){disposed=true;stop("Stopped");h.removeCallbacksAndMessages(null);if(selector!=null)wm.removeView(selector);if(controls!=null)wm.removeView(controls);instance=null;super.onDestroy();}
}
