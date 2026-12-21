package id.oskeys.keyboard;

import android.animation.ValueAnimator;
import android.content.Context;
import android.media.AudioManager;
import android.graphics.*;
import android.graphics.drawable.Drawable;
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
    private final ArrayList<KeyCap> letterViews = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF area = new RectF();
    private boolean upper, caps, secure, predict = true;
    private int page;
    private String enterLabel = "↵";
    private int bubbleSerial;
    private float waterPhase;
    private ValueAnimator waterAnimator;
    private final Path ripple = new Path();
    GlassPanel(Context context, Prefs prefs, Sink sink) {
        super(context); this.prefs=prefs; this.sink=sink;
        setWillNotDraw(false); setClipChildren(false);setClipToPadding(false);
        setPadding(dp(5),dp(3),dp(5),dp(2));
        body=new LinearLayout(context);body.setOrientation(LinearLayout.VERTICAL);body.setClipChildren(false);
        addView(body,new LayoutParams(-1,-2));
        bubble=new TextView(context);bubble.setTextSize(32);bubble.setGravity(Gravity.CENTER);
        bubble.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        bubble.setVisibility(INVISIBLE);bubble.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(bubble,new LayoutParams(dp(51),dp(62)));
        rebuild();
    }
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private int ink(){return prefs.dark()?0xfffafafa:0xff141414;}
    private int muted(){return prefs.dark()?0xffb3b3b3:0xff565656;}
    private boolean animationsEnabled(){return !prefs.eco()&&prefs.get("animations",true);}
    private boolean liquid(){return !"Frosted".equals(prefs.glass());}
    private boolean hybrid(){return "Hybrid".equals(prefs.glass());}
    private int alpha(int rgb,int percent){return (rgb&0x00ffffff)|(Math.round(Math.max(0,Math.min(100,percent))*255f/100f)<<24);}
    private GradientDrawable solid(int color,float radius,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
        if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private GradientDrawable keyShape(boolean special,boolean active){
        boolean dark=prefs.dark();
        int color=dark?(special?0xff292929:0xff353535):(special?0xffc8c8c8:0xfff9f9f9);
        if(active)color=dark?0xff686868:0xffa5a5a5;
        int line=prefs.eco()||!liquid()?0:dark?0x597f7f7f:0x71999999;
        return solid(alpha(color,active?100:prefs.keyOpacity()),prefs.radius()+(liquid()?(hybrid()?2:3):0),line);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);int w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
        area.set(0,0,w,h+dp(21));
        paint.setColor(alpha(prefs.dark()?Color.BLACK:Color.WHITE,prefs.opacity()));
        paint.setStyle(Paint.Style.FILL);c.drawRoundRect(area,dp(23),dp(23),paint);
        if(liquid()&&prefs.get("water",true)&&!prefs.eco()&&prefs.opacity()>0){
            int save=c.save();Path clip=new Path();clip.addRoundRect(area,dp(23),dp(23),Path.Direction.CW);c.clipPath(clip);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));
            paint.setColor(alpha(prefs.dark()?0xffeeeeee:0xff555555,Math.round(prefs.waterIntensity()*.46f)));
            float amp=dp(9),step=dp(26);
            for(int k=-1;k<Math.ceil(h/step)+1;k++){
                ripple.reset();
                for(int x=0;x<=w+dp(8);x+=dp(8)){
                    float y=k*step+amp*(float)Math.sin(x/(float)dp(49)+waterPhase+k*.49)+dp(3)*(float)Math.sin(x/(float)dp(19)-waterPhase*.5+k);
                    if(x==0)ripple.moveTo(x,y);else ripple.lineTo(x,y);
                }c.drawPath(ripple,paint);
            }
            paint.setStyle(Paint.Style.FILL);c.restoreToCount(save);
        }
        if(liquid()&&!prefs.eco()){
            paint.setColor(prefs.dark()?0x70aaaaaa:0x60aaaaaa);paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));area.set(dp(.5f),dp(.5f),w-dp(.5f),h+dp(21));
            c.drawRoundRect(area,dp(23),dp(23),paint);paint.setStyle(Paint.Style.FILL);
        }
    }
    void state(boolean shift,boolean capsLock,boolean password,boolean suggestions,int mode,String enter){
        upper=shift;caps=capsLock;secure=password;predict=suggestions;page=mode;enterLabel=enter;rebuild();
    }
    void refresh(){rebuild();}
    void setShift(boolean shift,boolean capsLock){
        upper=shift;caps=capsLock;
        for(KeyCap t:letterViews){
            String key=(String)t.getTag();
            if("SHIFT".equals(key))t.icon(caps?R.drawable.ic_caps:upper?R.drawable.ic_shift_on:R.drawable.ic_shift);
            else{t.setText(upper?key.toUpperCase(Locale.ROOT):key);t.setContentDescription(t.getText());}
        }
    }
    void showSuggestions(List<String> list){
        for(int i=0;i<suggestionViews.size();i++){
            TextView t=suggestionViews.get(i);String s=i<list.size()?list.get(i):"";
            t.setText(s);t.setEnabled(!s.isEmpty());t.setContentDescription(s);
        }
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();syncWater();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(prefs!=null){if(visibility==VISIBLE)syncWater();else stopWater();}}
    @Override protected void onDetachedFromWindow(){stopWater();handler.removeCallbacksAndMessages(null);bubble.animate().cancel();super.onDetachedFromWindow();}
    private void stopWater(){if(waterAnimator!=null){waterAnimator.cancel();waterAnimator=null;}}
    private void syncWater(){
        if(!isAttachedToWindow()||getWindowVisibility()!=VISIBLE||!liquid()||!prefs.get("water",true)||!animationsEnabled()){stopWater();return;}
        if(waterAnimator!=null)return;
        waterAnimator=ValueAnimator.ofFloat(0f,(float)(Math.PI*2));waterAnimator.setDuration(prefs.beta()?6500:10500);
        waterAnimator.setRepeatCount(ValueAnimator.INFINITE);waterAnimator.setInterpolator(new android.view.animation.LinearInterpolator());
        waterAnimator.addUpdateListener(a->{waterPhase=(float)a.getAnimatedValue();invalidate();});waterAnimator.start();
    }
    private int keyHeight(){
        int width=getResources().getConfiguration().screenWidthDp,height=getResources().getConfiguration().screenHeightDp;
        int base=width>height?34:width<350?44:49;
        if(page==0&&prefs.get("number_row",false))base=Math.round(base*.86f);
        int scaled=Math.round(base*prefs.height()/100f);
        if(height>0)scaled=Math.min(scaled,Math.max(28,(height-105)/5));
        return dp(scaled);
    }
    private void rebuild(){
        handler.removeCallbacksAndMessages(null);bubble.animate().cancel();bubble.setVisibility(INVISIBLE);bubbleSerial++;
        body.removeAllViews();suggestionViews.clear();letterViews.clear();
        LinearLayout toolbar=new LinearLayout(getContext());toolbar.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(39)));
        boolean showBar=prefs.get("toolbar",true);toolbar.setVisibility(showBar?VISIBLE:GONE);
        if(predict&&page==0&&!secure){
            for(int i=0;i<3;i++){
                if(i>0){View divider=new View(getContext());divider.setBackgroundColor(prefs.dark()?0x3cffffff:0x38000000);toolbar.addView(divider,new LinearLayout.LayoutParams(dp(1),dp(18)));}
                TextView t=plain("",15,ink());t.setSingleLine(true);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.setPadding(dp(4),0,dp(4),0);
                toolbar.addView(t,new LinearLayout.LayoutParams(0,-1,1));suggestionViews.add(t);
                t.setSoundEffectsEnabled(false);t.setOnClickListener(v->{feedback(t);String value=t.getText().toString();if(!value.isEmpty())sink.suggestion(value);});
            }
        }else{
            TextView t=plain(secure?"Privat":page==3?"Emoji":page==4?"Angka":"OSkeys",13,muted());
            toolbar.addView(t,new LinearLayout.LayoutParams(-1,-1));
        }
        if(page==4){
            row(new String[]{"1","2","3"},0);row(new String[]{"4","5","6"},0);row(new String[]{"7","8","9"},0);
            row(new String[]{"-","0",".","DEL","ENTER"},0);
        }else if(page==3){
            row(new String[]{"😀","😂","🥹","😍","😭","😎","🥰"},0);
            row(new String[]{"👍","🔥","❤️","✨","🙏","🎉","💀"},0);
            row(new String[]{"😅","🤔","😴","😆","🥳","💯","DEL"},0);
            row(new String[]{"ABC","SPACE","ENTER"},0);
        }else{
            String[] rows=page==0?new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"}:
                page==1?new String[]{"1234567890","@#$%&-+()","!?.,:;/'"}:new String[]{"~`|•√π÷×¶∆","£€¥¢^°={}","_©®™[]<>"};
            if(page==0&&prefs.get("number_row",false))row(chars("1234567890"),0);
            row(chars(rows[0]),0);row(chars(rows[1]),page==0?14:0);
            ArrayList<String> third=new ArrayList<>();third.add(page==0?"SHIFT":page==1?"MORE":"NUM");
            Collections.addAll(third,chars(rows[2]));third.add("DEL");row(third.toArray(new String[0]),0);
            row(new String[]{page==0?"NUM":"ABC",",","SPACE",".","ENTER"},0);
        }
        LinearLayout footer=new LinearLayout(getContext());footer.setGravity(Gravity.CENTER_VERTICAL);footer.setPadding(dp(5),0,dp(5),0);
        body.addView(footer,new LinearLayout.LayoutParams(-1,dp(35)));
        footerButton(footer,page==3?0:R.drawable.ic_emoji,page==3?"ABC":"","Emoji",()->sink.key(page==3?"ABC":"EMOJI"));
        footerButton(footer,R.drawable.ic_globe,"","Ganti keyboard",sink::picker);
        View spacer=new View(getContext());footer.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        TextView brand=plain(prefs.language().equals("Auto")?"ID / EN":prefs.language(),11,muted());footer.addView(brand,new LinearLayout.LayoutParams(dp(52),-1));
        footerButton(footer,R.drawable.ic_settings,"","Pengaturan OSkeys",sink::settings);
        stopWater();syncWater();invalidate();
    }
    private void footerButton(LinearLayout footer,int icon,String label,String description,Runnable action){
        KeyCap t=new KeyCap(getContext());t.setText(label);t.setTextSize(13);t.setTextColor(ink());t.icon(icon);t.setContentDescription(description);
        footer.addView(t,new LinearLayout.LayoutParams(dp(43),-1));t.setSoundEffectsEnabled(false);t.setOnClickListener(v->{feedback(t);action.run();});
    }
    private String[] chars(String s){String[] out=new String[s.length()];for(int i=0;i<s.length();i++)out[i]=s.substring(i,i+1);return out;}
    private TextView plain(String s,int sp,int color){
        TextView t=new TextView(getContext());t.setGravity(Gravity.CENTER);t.setText(s);t.setTextSize(sp);t.setTextColor(color);t.setIncludeFontPadding(false);return t;
    }
    private final class KeyCap extends TextView {
        Drawable artwork;
        KeyCap(Context c){super(c);setGravity(Gravity.CENTER);setIncludeFontPadding(false);setSingleLine(true);setTextColor(ink());}
        void icon(int id){artwork=id==0?null:getContext().getDrawable(id);if(artwork!=null){artwork=artwork.mutate();artwork.setTint(ink());setText("");}invalidate();}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);if(artwork!=null){int s=Math.min(dp(24),Math.min(getWidth()-dp(6),getHeight()-dp(6)));if(s>0){int x=(getWidth()-s)/2,y=(getHeight()-s)/2;artwork.setBounds(x,y,x+s,y+s);artwork.draw(c);}}
        }
    }
    private void row(String[] keys,int inset){
        LinearLayout line=new LinearLayout(getContext());line.setGravity(Gravity.CENTER);line.setClipChildren(false);line.setClipToPadding(false);
        line.setPadding(dp(inset),0,dp(inset),0);body.addView(line,new LinearLayout.LayoutParams(-1,keyHeight()+dp(6)));
        for(String key:keys){
            boolean special=key.length()>1&&!isEmoji(key);String label=key;float weight=1;int icon=0;
            switch(key){
                case "SHIFT":icon=caps?R.drawable.ic_caps:upper?R.drawable.ic_shift_on:R.drawable.ic_shift;weight=1.45f;break;
                case "DEL":icon=R.drawable.ic_backspace;weight=1.45f;break;
                case "SPACE":label=" ";weight=4.9f;break;
                case "ENTER":label=enterLabel;icon="↵".equals(label)?R.drawable.ic_enter:"✓".equals(label)?R.drawable.ic_check:"Cari".equals(label)?R.drawable.ic_search:0;weight=1.7f;break;
                case "NUM":label="123";weight=1.5f;break;
                case "ABC":label="ABC";weight=1.5f;break;
                case "MORE":label="#+=";weight=1.4f;break;
                default:if(upper&&page==0)label=key.toUpperCase(Locale.ROOT);
            }
            KeyCap t=new KeyCap(getContext());t.setText(label);t.setTextSize(special?14:prefs.fontSize());
            t.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));t.setBackground(keyShape(special,false));t.icon(icon);
            t.setContentDescription(special?desc(key):label);t.setTag(key);
            if("SHIFT".equals(key)||(page==0&&key.length()==1&&Character.isLetter(key.charAt(0))))letterViews.add(t);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,weight);p.setMargins(dp(prefs.gap()),dp(2),dp(prefs.gap()),dp(4));line.addView(t,p);
            t.setSoundEffectsEnabled(false);t.setOnClickListener(v->sink.key(key));attachTouch(t,key,special);
        }
    }
    private boolean isEmoji(String s){return !s.isEmpty()&&s.codePointAt(0)>=0x2600;}
    private String desc(String k){
        switch(k){case "SPACE":return "Spasi";case "DEL":return "Hapus";case "SHIFT":return "Shift";case "ENTER":return "Enter";case "NUM":return "Angka dan simbol";case "ABC":return "Huruf";default:return k;}
    }
    private void feedback(View v){
        if(prefs.get("haptic",true))v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if(prefs.get("sound",false)){
            AudioManager audio=(AudioManager)getContext().getSystemService(Context.AUDIO_SERVICE);
            if(audio!=null)audio.playSoundEffect(AudioManager.FX_KEY_CLICK);
        }
    }
    private void attachTouch(KeyCap v,String key,boolean special){
        v.setOnTouchListener(new OnTouchListener(){
            boolean down,repeated,inside;int myBubble;
            final Runnable repeat=new Runnable(){public void run(){if(down&&inside&&v.isAttachedToWindow()){repeated=true;sink.key(key);handler.postDelayed(this,60);}}};
            private void stop(){
                down=false;handler.removeCallbacks(repeat);v.animate().cancel();v.setBackground(keyShape(special,false));
                if(animationsEnabled())v.animate().scaleX(1).scaleY(1).setDuration(prefs.beta()?220:155).setInterpolator(new OvershootInterpolator(prefs.beta()?2.6f:1.5f)).start();
                else{v.setScaleX(1);v.setScaleY(1);}
                if(myBubble==bubbleSerial)hideBubble();
            }
            public boolean onTouch(View view,MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        down=true;inside=true;repeated=false;myBubble=0;v.animate().cancel();v.setBackground(keyShape(special,true));
                        feedback(v);
                        if(animationsEnabled())v.animate().scaleX(.94f).scaleY(.89f).setDuration(55).start();
                        if(!special&&!secure&&prefs.get("popup",true)&&!prefs.eco()&&page!=3){myBubble=++bubbleSerial;showBubble(v,v.getText().toString());}
                        if("DEL".equals(key))handler.postDelayed(repeat,prefs.repeatDelay());return true;
                    case MotionEvent.ACTION_MOVE:inside=e.getX()>=-dp(8)&&e.getX()<=v.getWidth()+dp(8)&&e.getY()>=-dp(16)&&e.getY()<=v.getHeight()+dp(16);return true;
                    case MotionEvent.ACTION_UP:boolean fire=down&&inside&&!repeated;stop();if(fire)v.performClick();return true;
                    case MotionEvent.ACTION_CANCEL:stop();return true;
                    default:return true;
                }
            }
        });
    }
    private void showBubble(TextView v,String label){
        if(getWidth()<1)return;int[] a=new int[2],b=new int[2];v.getLocationInWindow(a);getLocationInWindow(b);
        bubble.setText(label);bubble.setTextColor(ink());bubble.setBackground(solid(prefs.dark()?0xff494949:0xfffafafa,liquid()?18:13,prefs.dark()?0xff777777:0xffbdbdbd));bubble.setElevation(dp(8));
        bubble.setX(Math.max(dp(1),Math.min(getWidth()-dp(52),a[0]-b[0]+(v.getWidth()-dp(51))/2f)));
        bubble.setY(Math.max(0,a[1]-b[1]-dp(53)));bubble.animate().cancel();bubble.setVisibility(VISIBLE);
        bubble.setScaleX(.77f);bubble.setScaleY(.70f);bubble.setAlpha(1);
        if(animationsEnabled())bubble.animate().scaleX(1).scaleY(1).setDuration(prefs.beta()?220:160).setInterpolator(new OvershootInterpolator(prefs.beta()?2.7f:1.7f)).start();
        else{bubble.setScaleX(1);bubble.setScaleY(1);}
    }
    private void hideBubble(){bubble.animate().cancel();int serial=bubbleSerial;if(animationsEnabled())bubble.animate().alpha(0).scaleX(.88f).scaleY(.78f).setDuration(85).withEndAction(()->{if(serial==bubbleSerial)bubble.setVisibility(INVISIBLE);}).start();else bubble.setVisibility(INVISIBLE);}
}
