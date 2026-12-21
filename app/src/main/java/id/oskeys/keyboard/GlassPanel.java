package id.oskeys.keyboard;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.*;
import java.util.*;

final class GlassPanel extends FrameLayout {
    interface Sink { void key(String value); void suggestion(String value); void settings(); void picker(); }
    private final Prefs prefs;
    private final Sink sink;
    private final LinearLayout body;
    private final TextView bubble;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<TextView> suggestionViews = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF area = new RectF();
    private final ArrayList<View> letterViews = new ArrayList<>();
    private boolean upper, caps, secure, predict = true;
    private int page; // 0 letters, 1 symbols, 2 more symbols, 3 emoji, 4 number
    private String enterLabel = "↵";
    private ValueAnimator shimmer;
    private float phase;
    private final int gap;
    GlassPanel(Context context, Prefs prefs, Sink sink) {
        super(context); this.prefs=prefs; this.sink=sink; gap=dp(2.5f);
        setWillNotDraw(false); setClipChildren(false); setClipToPadding(false);
        setPadding(dp(7),dp(8),dp(7),dp(5));
        body=new LinearLayout(context); body.setOrientation(LinearLayout.VERTICAL);
        body.setClipChildren(false); body.setClipToPadding(false);
        addView(body,new LayoutParams(-1,-2));
        bubble = new TextView(context);
        bubble.setTextSize(30); bubble.setGravity(Gravity.CENTER);
        bubble.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        bubble.setVisibility(INVISIBLE); bubble.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(bubble,new LayoutParams(dp(54),dp(65)));
        rebuild();
    }
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private int ink(){return prefs.dark()?0xffeef9fb:0xff172b39;}
    private int tint(){return prefs.dark()?0xff8cf3eb:0xff006d73;}
    private boolean animationsEnabled(){return !prefs.eco()&&prefs.get("animations",true);}
    private boolean liquid(){return !"Frosted".equals(prefs.glass());}
    private boolean frosted(){return !"Liquid".equals(prefs.glass());}
    void state(boolean shift,boolean capsLock,boolean password,boolean suggestions,int mode,String enter) {
        upper=shift; caps=capsLock; secure=password; predict=suggestions; page=mode; enterLabel=enter;
        rebuild();
    }
    void refresh(){rebuild();}
    void setShift(boolean shift,boolean capsLock) {
        upper=shift; caps=capsLock;
        for(View v:letterViews) {
            TextView t=(TextView)v;
            String key=(String)t.getTag();
            if("SHIFT".equals(key)){t.setText(caps?"⇪":upper?"⬆":"⇧"); t.setTextColor(upper?tint():ink());}
            else t.setText(upper?key.toUpperCase(Locale.ROOT):key);
        }
    }
    void showSuggestions(List<String> list){
        for(int i=0;i<suggestionViews.size();i++){
            TextView t=suggestionViews.get(i);
            String s=i<list.size()?list.get(i):"";
            t.setText(s); t.setEnabled(!s.isEmpty()); t.setContentDescription(s);
        }
    }
    private GradientDrawable shape(int top,int bottom,float radius,int stroke) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});
        d.setCornerRadius(dp(radius)); if(stroke!=0)d.setStroke(dp(1),stroke); return d;
    }
    private GradientDrawable keyShape(boolean special,boolean active){
        boolean d=prefs.dark();
        int top=d?(special?0xff43576b:0xff405563):(special?0xffb9d6d9:0xfff2ffff);
        int bottom=d?(special?0xff293b4b:0xff293944):(special?0xff9dbfc4:0xffd4e9e9);
        if(prefs.eco()){top=bottom=d?(special?0xff344958:0xff30404c):(special?0xffbed4d9:0xffe6f0f2);}
        else if(liquid()){top=d?0xff536c7c:0xfffaffff; if(special)bottom=d?0xff324957:0xffaacdd0;}
        if(active){top=d?0xff79c6cc:0xff71cfd1; bottom=d?0xff3a7e88:0xff42a4a7;}
        return shape(top,bottom, liquid()?14:10, prefs.eco()?0:d?0x50c9fff9:0xbaffffff);
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w=getWidth(),h=getHeight(); if(w<1||h<1)return;
        area.set(0,0,w,h+dp(25));
        boolean d=prefs.dark(); float b=prefs.brightness()/100f;
        int base=d?Color.rgb((int)(13+b*32),(int)(21+b*36),(int)(32+b*40)):
            Color.rgb((int)(181+b*60),(int)(203+b*42),(int)(210+b*40));
        paint.setShader(null);paint.setColor(base);
        c.drawRoundRect(area,dp(27),dp(27),paint);
        if(!prefs.eco()){
            int save=c.save(); Path clip=new Path();clip.addRoundRect(area,dp(27),dp(27),Path.Direction.CW);c.clipPath(clip);
            if(frosted()){
                orb(c,w*.13f,h*.31f,Math.max(w,h)*.72f,d?0x526ad4dc:0x70ffffff);
                orb(c,w*.88f,h*.73f,Math.max(w,h)*.72f,d?0x467c88d7:0x6178a8e2);
            }
            if(liquid()){
                float x=w*(prefs.beta()? .5f+.37f*(float)Math.sin(phase*6.283):.7f);
                orb(c,x,h*.12f,Math.max(w,h)*.68f,d?0x5d8af9ed:0x8cffffff);
                paint.setShader(new LinearGradient(0,0,w,h,new int[]{0x70ffffff,0x10ffffff,0x00ffffff,0x36bbfaff},null,Shader.TileMode.CLAMP));
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(1.6f));c.drawRoundRect(area,dp(27),dp(27),paint);paint.setStyle(Paint.Style.FILL);
            }
            c.restoreToCount(save); paint.setShader(null);
        }
    }
    private void orb(Canvas c,float x,float y,float radius,int color){
        paint.setShader(new RadialGradient(x,y,radius,new int[]{color,color&0x00ffffff},null,Shader.TileMode.CLAMP));
        c.drawRect(0,0,getWidth(),getHeight(),paint);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();updateAnimation();}
    @Override protected void onDetachedFromWindow(){stopAnimation();handler.removeCallbacksAndMessages(null);super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility); if(visibility==VISIBLE)updateAnimation();else stopAnimation();}
    private void stopAnimation(){if(shimmer!=null){shimmer.cancel();shimmer=null;}}
    private void updateAnimation(){
        if(!isAttachedToWindow()||getWindowVisibility()!=VISIBLE||!prefs.beta()||!animationsEnabled()||!liquid()){stopAnimation();return;}
        if(shimmer!=null)return;
        shimmer=ValueAnimator.ofFloat(0,1);shimmer.setDuration(6500);shimmer.setRepeatCount(ValueAnimator.INFINITE);
        shimmer.setInterpolator(new android.view.animation.LinearInterpolator());
        shimmer.addUpdateListener(a->{phase=(float)a.getAnimatedValue();invalidate();});shimmer.start();
    }
    private int keyHeight(){
        int width=getResources().getConfiguration().screenWidthDp;
        int height=getResources().getConfiguration().screenHeightDp;
        int base=width>height?36:width<350?46:51;
        int scaled=Math.round(base*prefs.height()/100f);
        if(height>0)scaled=Math.min(scaled,Math.max(31,(height-80)/5));
        return dp(scaled);
    }
    private void rebuild() {
        handler.removeCallbacksAndMessages(null); bubble.animate().cancel();bubble.setVisibility(INVISIBLE);
        body.removeAllViews();suggestionViews.clear();letterViews.clear();
        LinearLayout toolbar=new LinearLayout(getContext());toolbar.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(40)));
        TextView mark=plain("◈",21,tint());mark.setContentDescription("Pengaturan OSkeys");
        toolbar.addView(mark,new LinearLayout.LayoutParams(dp(36),-1));mark.setOnClickListener(v->sink.settings());
        if(predict&&page==0&&!secure) {
            for(int i=0;i<3;i++){
                TextView s=plain("",15,ink());s.setSingleLine(true);s.setEllipsize(android.text.TextUtils.TruncateAt.END);s.setPadding(dp(3),0,dp(3),0);
                toolbar.addView(s,new LinearLayout.LayoutParams(0,-1,1));suggestionViews.add(s);
                s.setOnClickListener(v->{String value=s.getText().toString();if(!value.isEmpty())sink.suggestion(value);});
            }
        } else {
            TextView t=plain(secure?"Mode privat":page==3?"Emoji":page==4?"Angka":"OSkeys",13,ink());
            toolbar.addView(t,new LinearLayout.LayoutParams(0,-1,1));
        }
        TextView globe=plain("◎",23,tint());globe.setContentDescription("Ganti keyboard");
        toolbar.addView(globe,new LinearLayout.LayoutParams(dp(36),-1));globe.setOnClickListener(v->sink.picker());
        if(page==4){
            row(new String[]{"1","2","3"},0);row(new String[]{"4","5","6"},0);row(new String[]{"7","8","9"},0);
            row(new String[]{"-","0",".","DEL","ENTER"},0);
        }else if(page==3){
            row(new String[]{"😀","😂","🥹","😍","😭","😎","🥰"},0);row(new String[]{"👍","🔥","❤️","✨","🙏","🎉","💀"},0);
            row(new String[]{"😅","🤔","😴","😆","🥳","💯","DEL"},0);row(new String[]{"ABC","SPACE","ENTER"},0);
        }else{
            String[] rows=page==0?new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"}:
                page==1?new String[]{"1234567890","@#$%&-+()","!?.,:;/'"}:new String[]{"~`|•√π÷×¶∆","£€¥¢^°={}","_©®™[]<>"};
            row(chars(rows[0]),0);row(chars(rows[1]),page==0?15:0);
            ArrayList<String> third=new ArrayList<>();third.add(page==0?"SHIFT":page==1?"MORE":"NUM");
            Collections.addAll(third,chars(rows[2]));third.add("DEL");row(third.toArray(new String[0]),0);
            row(new String[]{page==0?"NUM":"ABC","EMOJI",",","SPACE",".","ENTER"},0);
        }
        updateAnimation();invalidate();
    }
    private String[] chars(String s){String[] out=new String[s.length()];for(int i=0;i<s.length();i++)out[i]=s.substring(i,i+1);return out;}
    private TextView plain(String s,int sp,int color){
        TextView t=new TextView(getContext());t.setGravity(Gravity.CENTER);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setIncludeFontPadding(false);t.setFontFeatureSettings("kern");return t;
    }
    private void row(String[] keys,int inset){
        LinearLayout line=new LinearLayout(getContext());line.setGravity(Gravity.CENTER);line.setClipChildren(false);line.setClipToPadding(false);
        line.setPadding(dp(inset),0,dp(inset),0); body.addView(line,new LinearLayout.LayoutParams(-1,keyHeight()+dp(7)));
        for(String key:keys){
            boolean special=key.length()>1&&!isEmoji(key);String label=key;float weight=1;
            switch(key){
                case "SHIFT":label=caps?"⇪":upper?"⬆":"⇧";weight=1.28f;break;
                case "DEL":label="⌫";weight=1.3f;break;
                case "SPACE":label="OSkeys  ·  "+prefs.language();weight=4.2f;break;
                case "ENTER":label=enterLabel;weight=1.45f;break;
                case "NUM":label="123";weight=1.5f;break;
                case "ABC":label="ABC";weight=1.5f;break;
                case "MORE":label="#+=";weight=1.3f;break;
                case "EMOJI":label="☺";weight=1.05f;break;
                default:if(upper&&page==0)label=key.toUpperCase(Locale.ROOT);
            }
            TextView t=plain(label,"SPACE".equals(key)?12:"ENTER".equals(key)&&label.length()>2?13:special&&label.length()>2?14:20,ink());
            t.setSingleLine(true);t.setBackground(keyShape(special,false));
            t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            t.setContentDescription(special?desc(key):label);t.setTag(key);
            if("SHIFT".equals(key)||(page==0&&key.length()==1&&Character.isLetter(key.charAt(0))))letterViews.add(t);
            if("SHIFT".equals(key)&&upper)t.setTextColor(tint());
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,weight);p.setMargins(gap,dp(2),gap,dp(5));line.addView(t,p);
            t.setOnClickListener(v->sink.key(key));
            attachTouch(t,key,special);
        }
    }
    private boolean isEmoji(String s){return !s.isEmpty()&&(s.codePointAt(0)>0x2600||s.codePointAt(0)==0x2764);}
    private String desc(String k){
        switch(k){case "SPACE":return "Spasi";case "DEL":return "Hapus";case "SHIFT":return "Shift";case "ENTER":return "Enter";case "NUM":return "Angka dan simbol";case "ABC":return "Huruf";case "EMOJI":return "Emoji";default:return k;}
    }
    private void attachTouch(TextView v,String key,boolean special){
        v.setOnTouchListener(new OnTouchListener(){
            boolean down,repeated,inside;
            final Runnable repeat=new Runnable(){public void run(){if(down&&inside){repeated=true;sink.key(key);handler.postDelayed(this,65);}}};
            private void stop(){down=false;handler.removeCallbacks(repeat);v.animate().cancel();v.setBackground(keyShape(special,false));if(animationsEnabled())v.animate().scaleX(1).scaleY(1).setDuration(210).setInterpolator(new OvershootInterpolator(2.2f)).start();else{v.setScaleX(1);v.setScaleY(1);}hideBubble();}
            public boolean onTouch(View view,android.view.MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        down=true;inside=true;repeated=false;
                        v.animate().cancel();v.setBackground(keyShape(special,true));
                        if(prefs.get("haptic",true))v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        if(animationsEnabled())v.animate().scaleX(.91f).scaleY(.88f).setDuration(65).start();
                        if(!special&&!secure&&prefs.get("popup",true)&&!prefs.eco()&&page!=3)showBubble(v,v.getText().toString());
                        if("DEL".equals(key))handler.postDelayed(repeat,390);
                        return true;
                    case MotionEvent.ACTION_MOVE:inside=e.getX()>=-dp(8)&&e.getX()<=v.getWidth()+dp(8)&&e.getY()>=-dp(16)&&e.getY()<=v.getHeight()+dp(16);return true;
                    case MotionEvent.ACTION_UP:
                        boolean fire=down&&inside&&!repeated;stop();if(fire)v.performClick();return true;
                    case MotionEvent.ACTION_CANCEL:stop();return true;
                    default:return true;
                }
            }
        });
    }
    private void showBubble(TextView v,String label){
        if(getWidth()<1)return;
        int[] a=new int[2],b=new int[2];v.getLocationInWindow(a);getLocationInWindow(b);
        bubble.setText(label);bubble.setTextColor(ink());bubble.setBackground(keyShape(false,true));bubble.setElevation(dp(8));
        bubble.setX(Math.max(dp(4),Math.min(getWidth()-dp(58),a[0]-b[0]+(v.getWidth()-dp(54))/2f)));
        bubble.setY(Math.max(0,a[1]-b[1]-dp(60)));
        bubble.animate().cancel();bubble.setVisibility(VISIBLE);bubble.setScaleX(.70f);bubble.setScaleY(.70f);bubble.setAlpha(1);
        if(animationsEnabled())bubble.animate().scaleX(1).scaleY(1).setDuration(240).setInterpolator(new OvershootInterpolator(2.4f)).start();
        else {bubble.setScaleX(1);bubble.setScaleY(1);}
    }
    private void hideBubble(){bubble.animate().cancel(); if(animationsEnabled())bubble.animate().alpha(0).scaleX(.8f).scaleY(.8f).setDuration(95).withEndAction(()->bubble.setVisibility(INVISIBLE)).start();else bubble.setVisibility(INVISIBLE);}
}
