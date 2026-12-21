package id.oskeys.keyboard;

import android.app.Activity;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;

public final class SettingsActivity extends Activity {
    private static final int BG=0xff101010,CARD=0xff202020,INK=0xfff5f5f5,MUTED=0xffaaaaaa,STROKE=0xff3a3a3a;
    private Prefs prefs;private LinearLayout content;private GlassPanel preview;private TextView status,sample;
    private boolean demoShift=true;private int demoPage;private String demoText="";
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=new Prefs(this);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(16),dp(18),dp(16),dp(28));content.setFocusableInTouchMode(true);
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);content.requestFocus();
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView appIcon=new ImageView(this);appIcon.setImageResource(R.drawable.oskeys_icon);head.addView(appIcon,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView logo=text("OSkeys",31,INK,true);logo.setPadding(dp(10),0,0,0);head.addView(logo);content.addView(head);
        TextView subtitle=text("Keyboard • Glass Edition",14,MUTED,false);subtitle.setPadding(dp(2),dp(5),0,dp(14));content.addView(subtitle);

        section("Keyboard aktif");
        LinearLayout setup=card();
        status=text("",15,INK,true);setup.addView(status);
        LinearLayout buttons=new LinearLayout(this);setup.addView(buttons);
        button(buttons,"Aktifkan",true,this::openImeSettings);
        button(buttons,"Pilih keyboard",false,()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        EditText test=new EditText(this);test.setHint("Uji keyboard sistem");test.setContentDescription("Uji keyboard sistem");test.setHintTextColor(MUTED);test.setTextColor(INK);
        test.setTextSize(16);test.setPadding(dp(12),dp(12),dp(12),dp(12));test.setBackground(round(0xff161616,12,STROKE));test.setSingleLine(true);
        test.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        setup.addView(test,new LinearLayout.LayoutParams(-1,dp(49)));

        section("Pratinjau langsung");
        LinearLayout demo=card();
        sample=text("Ketik di pratinjau",16,INK,false);sample.setMinHeight(dp(40));sample.setPadding(dp(10),dp(10),dp(10),dp(8));sample.setBackground(round(0xff303030,14,0));demo.addView(sample);
        preview=new GlassPanel(this,prefs,new GlassPanel.Sink(){
            public void key(String k){
                int previousPage=demoPage;
                switch(k){case "SHIFT":demoShift=!demoShift;preview.setShift(demoShift,false);return;
                    case "NUM":demoPage=1;break;case "MORE":demoPage=2;break;case "ABC":demoPage=0;break;case "EMOJI":demoPage=3;break;
                    case "DEL":if(!demoText.isEmpty())demoText=demoText.substring(0,demoText.offsetByCodePoints(demoText.length(),-1));break;
                    case "SPACE":demoText+=" ";break;case "ENTER":demoText+="\n";break;
                    default:demoText+=demoShift&&demoPage==0?k.toUpperCase(Locale.ROOT):k;demoShift=false;
                }
                if(demoText.length()>160)demoText=demoText.substring(demoText.length()-160);
                if(previousPage!=demoPage)updateDemo();else updateDemoText();
            }
            public void suggestion(String s){String w=Lexicon.wordBefore(demoText);demoText=demoText.substring(0,demoText.length()-w.length())+s+" ";updateDemoText();}
            public void settings(){Toast.makeText(SettingsActivity.this,"Geser ke bawah untuk pengaturan.",Toast.LENGTH_SHORT).show();}
            public void picker(){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();}
        });
        FrameLayout previewBackdrop=new FrameLayout(this);previewBackdrop.setBackground(round(0xff666666,23,0));
        LinearLayout.LayoutParams previewLayout=new LinearLayout.LayoutParams(-1,-2);previewLayout.topMargin=dp(9);demo.addView(previewBackdrop,previewLayout);
        previewBackdrop.addView(preview,new FrameLayout.LayoutParams(-1,-2));

        section("Tampilan");
        LinearLayout look=card();
        choices(look,"Warna keyboard","theme",new String[]{"Hitam","Putih","Sistem"},prefs.theme());
        choices(look,"Gaya permukaan","glass",new String[]{"Frosted","Liquid","Hybrid"},prefs.glass());
        slider(look,"Opacity background","opacity",0,100,prefs.opacity(),"%");
        slider(look,"Opacity tombol","key_opacity",25,100,prefs.keyOpacity(),"%");
        toggle(look,"Backdrop riak air (Liquid / Hybrid)","water",true);
        slider(look,"Intensitas riak air","water_intensity",0,100,prefs.waterIntensity(),"%");

        section("Ukuran & tata letak");
        LinearLayout layout=card();
        slider(layout,"Tinggi keyboard","height",75,135,prefs.height(),"%");
        slider(layout,"Ukuran huruf","font",16,27,prefs.fontSize()," sp");
        slider(layout,"Kelengkungan tombol","radius",4,18,prefs.radius()," dp");
        slider(layout,"Jarak antar tombol","gap",1,5,prefs.gap()," dp");
        toggle(layout,"Baris angka tambahan","number_row",false);
        toggle(layout,"Tampilkan toolbar saran","toolbar",true);

        section("Animasi & feedback");
        LinearLayout performance=card();
        choices(performance,"Mode performa","profile",new String[]{"Hemat","Normal","Beta"},prefs.profile());
        performance.addView(text("Hemat: statis • Normal: pantulan halus • Beta: spring ekstra elastis.",12,MUTED,false));
        toggle(performance,"Animasi pantul","animations",true);
        toggle(performance,"Bubble saat mengetik","popup",true);
        toggle(performance,"Getaran ketikan","haptic",true);
        toggle(performance,"Suara ketikan","sound",false);
        slider(performance,"Jeda tahan hapus","repeat_delay",200,700,prefs.repeatDelay()," ms");

        section("Mengetik");
        LinearLayout typing=card();
        choices(typing,"Bahasa saran","language",new String[]{"Auto","ID","EN"},prefs.language());
        toggle(typing,"Saran kata offline","suggestions",true);
        toggle(typing,"Koreksi otomatis dasar","autocorrect",false);
        toggle(typing,"Kapital otomatis","capitalize",true);

        section("Lainnya");
        LinearLayout other=card();
        TextView reset=text("Reset semua pengaturan",15,INK,true);reset.setPadding(dp(4),dp(10),dp(4),dp(10));other.addView(reset);
        reset.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("Reset pengaturan?").setMessage("Semua preferensi kembali ke nilai awal.").setNegativeButton("Batal",null).setPositiveButton("Reset",(d,w)->{prefs.store.edit().clear().commit();recreate();}).show());
        other.addView(text("Privasi: OSkeys bekerja offline, tanpa izin internet, mikrofon atau penyimpanan. Input sensitif menonaktifkan saran kata.",12,MUTED,false));
        TextView version=text("OSkeys 1.1.0",12,MUTED,false);version.setGravity(Gravity.CENTER);version.setPadding(0,dp(24),0,0);content.addView(version);
        updateDemo();updateStatus();
    }
    private void openImeSettings(){
        try{startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));}catch(ActivityNotFoundException ex){startActivity(new Intent(Settings.ACTION_SETTINGS));}
    }
    private void updateDemo(){if(preview==null)return;preview.state(demoShift,false,false,prefs.get("suggestions",true),demoPage,"↵");updateDemoText();}
    private void updateDemoText(){if(preview==null)return;sample.setText(demoText.isEmpty()?"Ketik di pratinjau":demoText);preview.setShift(demoShift,false);preview.showSuggestions(Lexicon.suggestions(Lexicon.wordBefore(demoText),prefs.language()));}
    @Override protected void onResume(){super.onResume();updateStatus();updateDemo();}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)updateStatus();}
    private void updateStatus(){
        if(status==null)return;
        InputMethodManager im=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);boolean registered=false,enabled=false;
        for(InputMethodInfo i:im.getInputMethodList())if(getPackageName().equals(i.getPackageName()))registered=true;
        for(InputMethodInfo i:im.getEnabledInputMethodList())if(getPackageName().equals(i.getPackageName()))enabled=true;
        String current=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
        status.setText(current!=null&&current.startsWith(getPackageName()+"/")?"●  OSkeys aktif":enabled?"○  Diaktifkan — pilih keyboard":registered?"○  Siap diaktifkan":"○  IME belum terdeteksi — coba restart");
    }
    private GradientDrawable round(int color,int radius,int stroke){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));if(stroke!=0)g.setStroke(dp(1),stroke);return g;}
    private TextView text(String value,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(sp);t.setLineSpacing(dp(2),1);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;
    }
    private void section(String name){TextView title=text(name,17,INK,true);title.setPadding(dp(2),dp(19),0,dp(9));content.addView(title);}
    private LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(12),dp(12),dp(12),dp(12));c.setBackground(round(CARD,17,STROKE));content.addView(c,new LinearLayout.LayoutParams(-1,-2));return c;}
    private void button(LinearLayout row,String title,boolean primary,Runnable task){
        TextView b=text(title,14,primary?0xff101010:INK,true);b.setGravity(Gravity.CENTER);b.setPadding(dp(4),dp(12),dp(4),dp(12));b.setBackground(round(primary?INK:0xff303030,12,0));b.setOnClickListener(v->task.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(10),dp(2),dp(10));row.addView(b,lp);
    }
    private void choices(LinearLayout parent,String label,String key,String[] values,String value){
        TextView title=text(label,14,MUTED,true);title.setPadding(0,dp(9),0,dp(6));parent.addView(title);
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER);parent.addView(r);ArrayList<TextView> buttons=new ArrayList<>();
        for(String item:values){
            TextView b=text(item,14,item.equals(value)?0xff101010:INK,true);b.setGravity(Gravity.CENTER);b.setPadding(dp(2),dp(11),dp(2),dp(11));b.setBackground(round(item.equals(value)?INK:0xff333333,11,0));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),dp(6));r.addView(b,lp);buttons.add(b);
            b.setOnClickListener(v->{prefs.set(key,item);for(TextView t:buttons){boolean chosen=t==b;t.setBackground(round(chosen?INK:0xff333333,11,0));t.setTextColor(chosen?0xff101010:INK);}updateDemo();});
        }
    }
    private void slider(LinearLayout parent,String title,String key,int min,int max,int val,String suffix){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(10),0,0);parent.addView(row);
        TextView label=text(title,14,INK,true),value=text(val+suffix,14,MUTED,false);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));row.addView(value);
        SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(val-min);s.setContentDescription(title);parent.addView(s);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int progress,boolean user){if(user){int n=min+progress;prefs.set(key,n);value.setText(n+suffix);updateDemo();}}
            public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}
        });
    }
    private void toggle(LinearLayout parent,String name,String key,boolean initial){
        Switch s=new Switch(this);s.setText(name);s.setTextColor(INK);s.setTextSize(14);s.setChecked(prefs.get(key,initial));s.setPadding(0,dp(9),0,dp(9));s.setMinHeight(dp(44));
        s.setOnCheckedChangeListener((v,on)->{prefs.set(key,on);updateDemo();});parent.addView(s,new LinearLayout.LayoutParams(-1,-2));
    }
}
