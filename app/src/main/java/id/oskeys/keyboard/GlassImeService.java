package id.oskeys.keyboard;

import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.inputmethod.*;
import java.util.*;

public final class GlassImeService extends InputMethodService implements GlassPanel.Sink {
    private Prefs prefs;
    private GlassPanel panel;
    private boolean shift=true,caps,secure,canPredict,lettersOnly;
    private int page=0,action, inputClass;
    private long lastShift;
    private String enter="↵";
    @Override public void onCreate(){super.onCreate();prefs=new Prefs(this);}
    @Override public android.view.View onCreateInputView(){
        if(getWindow()!=null&&getWindow().getWindow()!=null){
            getWindow().getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        panel=new GlassPanel(this,prefs,this);updatePanel();return panel;
    }
    @Override public boolean onEvaluateFullscreenMode(){return false;}
    @Override public void onStartInput(EditorInfo attribute,boolean restarting){
        super.onStartInput(attribute,restarting);
        int type=attribute.inputType,variation=type&InputType.TYPE_MASK_VARIATION;
        inputClass=type&InputType.TYPE_MASK_CLASS;
        secure=(inputClass==InputType.TYPE_CLASS_TEXT&&(variation==InputType.TYPE_TEXT_VARIATION_PASSWORD||
                variation==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD||variation==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD))||
                (inputClass==InputType.TYPE_CLASS_NUMBER&&variation==InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        boolean specialText=variation==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||variation==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||
                variation==InputType.TYPE_TEXT_VARIATION_URI||variation==InputType.TYPE_TEXT_VARIATION_FILTER;
        lettersOnly=inputClass==InputType.TYPE_CLASS_TEXT;
        canPredict=lettersOnly&&!secure&&!specialText&&(type&InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)==0&&
                (attribute.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0;
        action=(attribute.imeOptions&EditorInfo.IME_FLAG_NO_ENTER_ACTION)!=0?EditorInfo.IME_ACTION_NONE:attribute.imeOptions&EditorInfo.IME_MASK_ACTION;
        switch(action){case EditorInfo.IME_ACTION_SEARCH:enter="Cari";break;case EditorInfo.IME_ACTION_SEND:enter="Kirim";break;
            case EditorInfo.IME_ACTION_NEXT:enter="Lanjut";break;case EditorInfo.IME_ACTION_DONE:enter="✓";break;
            case EditorInfo.IME_ACTION_GO:enter="Buka";break;case EditorInfo.IME_ACTION_PREVIOUS:enter="Balik";break;default:enter="↵";}
        caps=false;lastShift=0;
        page=(inputClass==InputType.TYPE_CLASS_NUMBER||inputClass==InputType.TYPE_CLASS_PHONE||inputClass==InputType.TYPE_CLASS_DATETIME)?4:0;
        shift=initialShift(attribute);
    }
    @Override public void onStartInputView(EditorInfo info,boolean restarting){
        super.onStartInputView(info,restarting);
        if(getWindow()!=null&&getWindow().getWindow()!=null){
            getWindow().getWindow().setNavigationBarColor(prefs.dark()?android.graphics.Color.BLACK:android.graphics.Color.WHITE);
            if(Build.VERSION.SDK_INT>=26){android.view.View decor=getWindow().getWindow().getDecorView();
                int flags=decor.getSystemUiVisibility();
                decor.setSystemUiVisibility(prefs.dark()?flags&~android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:flags|android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
        }
        updatePanel();
    }
    private boolean initialShift(EditorInfo info){
        if(!lettersOnly||secure||!prefs.get("capitalize",true))return false;
        InputConnection ic=getCurrentInputConnection();
        if(ic==null)return false;
        int request=info.inputType&(InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|InputType.TYPE_TEXT_FLAG_CAP_WORDS|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if(request==0)return false;
        return ic.getCursorCapsMode(request)!=0;
    }
    private void updatePanel(){
        if(panel!=null){panel.state(shift,caps,secure,canPredict&&prefs.get("suggestions",true),page,enter);refreshSuggestions();}
    }
    private String word(){
        if(!canPredict)return "";
        InputConnection ic=getCurrentInputConnection();if(ic==null)return "";
        CharSequence before=ic.getTextBeforeCursor(48,0);
        return Lexicon.wordBefore(before==null?"":before.toString());
    }
    private void refreshSuggestions(){
        if(panel==null)return;
        if(canPredict&&page==0&&prefs.get("suggestions",true))panel.showSuggestions(Lexicon.suggestions(word(),prefs.language()));
        else panel.showSuggestions(Collections.emptyList());
    }
    @Override public void onUpdateSelection(int oldStart,int oldEnd,int newStart,int newEnd,int candidatesStart,int candidatesEnd){
        super.onUpdateSelection(oldStart,oldEnd,newStart,newEnd,candidatesStart,candidatesEnd);
        refreshSuggestions();
    }
    @Override public void key(String value){
        InputConnection ic=getCurrentInputConnection();
        if(ic==null)return;
        switch(value){
            case "SHIFT":
                long now=SystemClock.uptimeMillis();
                if(caps){caps=false;shift=false;lastShift=0;}
                else if(shift&&lastShift>0&&now-lastShift<420){caps=true;lastShift=0;}
                else {shift=!shift;lastShift=now;}
                if(panel!=null)panel.setShift(shift,caps);return;
            case "NUM":page=1;updatePanel();return;
            case "MORE":page=2;updatePanel();return;
            case "ABC":page=0;updatePanel();return;
            case "EMOJI":page=3;updatePanel();return;
            case "DEL":delete(ic);break;
            case "SPACE":space(ic);break;
            case "ENTER":
                if(action!=EditorInfo.IME_ACTION_NONE&&action!=EditorInfo.IME_ACTION_UNSPECIFIED&&ic.performEditorAction(action))return;
                ic.commitText("\n",1);break;
            default:
                String text=shift&&page==0?value.toUpperCase(Locale.ROOT):value;
                ic.commitText(text,1);
                if(page==0&&shift&&!caps){shift=false;if(panel!=null)panel.setShift(false,false);}
        }
        if(!caps&&page==0&&prefs.get("capitalize",true)&&("SPACE".equals(value)||"ENTER".equals(value)||"DEL".equals(value))){
            EditorInfo info=getCurrentInputEditorInfo();if(info!=null){shift=initialShift(info);if(panel!=null)panel.setShift(shift,false);}
        }
        refreshSuggestions();
    }
    private void space(InputConnection ic){
        String original=word();
        String fix=canPredict&&prefs.get("autocorrect",false)?Lexicon.correction(original,prefs.language()):null;
        ic.beginBatchEdit();
        try{
            if(fix!=null&&!fix.equals(original)&&emptySelection(ic)){
                if(ic.deleteSurroundingText(original.length(),0))ic.commitText(fix,1);
            }
            ic.commitText(" ",1);
        } finally {ic.endBatchEdit();}
    }
    private boolean emptySelection(InputConnection ic){CharSequence s=ic.getSelectedText(0);return s==null||s.length()==0;}
    private void delete(InputConnection ic){
        if(secure||!emptySelection(ic)){
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);return;
        }
        CharSequence before=ic.getTextBeforeCursor(40,0);
        if(before==null||before.length()==0){sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);return;}
        String text=before.toString();
        int end=text.length(),start=text.offsetByCodePoints(end,-1);
        if(Build.VERSION.SDK_INT>=24){
            android.icu.text.BreakIterator iter=android.icu.text.BreakIterator.getCharacterInstance();
            iter.setText(text);int b=iter.preceding(end);if(b!=android.icu.text.BreakIterator.DONE)start=b;
        }else if(text.codePointAt(start)==0xfe0f&&start>0){start=text.offsetByCodePoints(start,-1);}
        if(!ic.deleteSurroundingText(end-start,0))sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
    }
    @Override public void suggestion(String value){
        if(!canPredict||!prefs.get("suggestions",true)||value.isEmpty())return;
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        String original=word();
        ic.beginBatchEdit();
        try {
            if(emptySelection(ic)&&!original.isEmpty()&&!ic.deleteSurroundingText(original.length(),0))return;
            ic.commitText(value+" ",1);
        }finally{ic.endBatchEdit();}
        shift=false;if(panel!=null)panel.setShift(false,caps);refreshSuggestions();
    }
    @Override public void settings(){
        Intent i=new Intent(this,SettingsActivity.class);i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);
    }
    @Override public void picker(){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();}
}
