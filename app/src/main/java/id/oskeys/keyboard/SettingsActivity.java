package id.oskeys.keyboard;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;

public final class SettingsActivity extends Activity {
    private static final int BG=0xff0e151f,CARD=0xff182634,INK=0xffe7f3f7,MUTED=0xffa4b9c8,ACCENT=0xff8cf3eb;
    private Prefs prefs; private LinearLayout content; private GlassPanel preview; private TextView status, sample;
    private boolean demoShift=true; private int demoPage; private String demoText="";
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=new Prefs(this);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(18),dp(22),dp(18),dp(28));
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);
        TextView logo=text("◈  OSkeys",33,ACCENT,true);content.addView(logo);
        content.addView(text("Keyboard pribadi, ringan dan berkilau.",15,MUTED,false));
        section("Aktivasi");
        LinearLayout setup=card();
        status=text("",14,ACCENT,true);setup.addView(status);
        button(setup,"1   Aktifkan OSkeys",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        button(setup,"2   Jadikan keyboard aktif",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        TextView info=text("Izin IME diberikan melalui pengaturan Android. OSkeys tidak meminta akses internet, kontak, penyimpanan, atau mikrofon.",13,MUTED,false);setup.addView(info);
        section("Pratinjau");
        LinearLayout demo=card();
        sample=text("Sentuh keyboard di bawah…",16,INK,false);sample.setMinHeight(dp(46));sample.setPadding(dp(10),dp(10),dp(10),dp(10));sample.setBackground(round(0xff101c28,14));demo.addView(sample);
        preview=new GlassPanel(this,prefs,new GlassPanel.Sink(){
            public void key(String k){
                int previousPage=demoPage;
                switch(k){case "SHIFT":demoShift=!demoShift;preview.setShift(demoShift,false);return;
                    case "NUM":demoPage=1;break;case "MORE":demoPage=2;break;case "ABC":demoPage=0;break;case "EMOJI":demoPage=3;break;
                    case "DEL":if(!demoText.isEmpty())demoText=demoText.substring(0,demoText.offsetByCodePoints(demoText.length(),-1));break;
                    case "SPACE":demoText+=" ";break;case "ENTER":demoText+="\n";break;
                    default:demoText+=demoShift&&demoPage==0?k.toUpperCase(Locale.ROOT):k;demoShift=false;
                }if(demoText.length()>140)demoText=demoText.substring(demoText.length()-140);
                if(previousPage!=demoPage)updateDemo();else updateDemoText();
            }
            public void suggestion(String s){String w=Lexicon.wordBefore(demoText);demoText=demoText.substring(0,demoText.length()-w.length())+s+" ";updateDemoText();}
            public void settings(){Toast.makeText(SettingsActivity.this,"Pengaturan tersedia di bawah.",Toast.LENGTH_SHORT).show();}
            public void picker(){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();}
        });
        LinearLayout.LayoutParams previewLayout=new LinearLayout.LayoutParams(-1,-2);previewLayout.topMargin=dp(10);demo.addView(preview,previewLayout);
        EditText test=new EditText(this);test.setHint("Uji keyboard aktif di sini");test.setHintTextColor(MUTED);test.setTextColor(INK);test.setTextSize(15);test.setSingleLine(false);
        test.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);demo.addView(test,new LinearLayout.LayoutParams(-1,-2));
        section("Tampilan");
        LinearLayout look=card();
        choices(look,"Jenis kaca","glass",new String[]{"Frosted","Liquid","Hybrid"},prefs.glass());
        choices(look,"Tema","theme",new String[]{"Sistem","Gelap","Terang"},prefs.theme());
        slider(look,"Tinggi keyboard","height",75,135,prefs.height(),"%");
        slider(look,"Kecerahan kaca","brightness",0,100,prefs.brightness(),"%");
        section("Performa");
        LinearLayout performance=card();
        choices(performance,"Profil efek","profile",new String[]{"Hemat","Normal","Beta"},prefs.profile());
        performance.addView(text("Hemat: warna statis, minim efek. Normal: glass dan bounce. Beta: cahaya dinamis eksperimental.",13,MUTED,false));
        toggle(performance,"Animasi pantul", "animations",true);
        toggle(performance,"Bubble saat mengetik","popup",true);
        toggle(performance,"Getaran sentuhan","haptic",true);
        section("Mengetik");
        LinearLayout typing=card();
        choices(typing,"Bahasa saran","language",new String[]{"Auto","ID","EN"},prefs.language());
        toggle(typing,"Saran kata offline","suggestions",true);
        toggle(typing,"Koreksi otomatis (opsional)","autocorrect",false);
        toggle(typing,"Kapital otomatis","capitalize",true);
        TextView priv=text("Privasi: teks hanya diproses sementara untuk saran lokal. Tidak ada riwayat ketikan, pelacakan, atau koneksi jaringan. Saran dinonaktifkan pada kolom sensitif.",13,MUTED,false);priv.setPadding(0,dp(12),0,0);typing.addView(priv);
        section("OSkeys · 1.0");
        content.addView(text("Glass appearance asli untuk Android. Bukan produk Apple. Mode Beta dapat lebih boros baterai.",13,MUTED,false));
        updateDemo();updateStatus();
    }
    private void updateDemo(){
        if(preview==null)return;
        preview.state(demoShift,false,false,prefs.get("suggestions",true),demoPage,"↵");
        updateDemoText();
    }
    private void updateDemoText(){
        if(preview==null)return;sample.setText(demoText.isEmpty()?"Sentuh keyboard di bawah…":demoText);
        preview.setShift(demoShift,false);
        preview.showSuggestions(Lexicon.suggestions(Lexicon.wordBefore(demoText),prefs.language()));
    }
    @Override protected void onResume(){super.onResume();updateStatus();updateDemo();}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)updateStatus();}
    private void updateStatus(){
        if(status==null)return;
        InputMethodManager im=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);boolean enabled=false;
        for(InputMethodInfo i:im.getEnabledInputMethodList())if(getPackageName().equals(i.getPackageName()))enabled=true;
        String current=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
        status.setText(current!=null&&current.startsWith(getPackageName()+"/")?"●  OSkeys aktif":enabled?"●  Diizinkan · pilih sebagai keyboard":"○  Belum diaktifkan");
    }
    private GradientDrawable round(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView text(String value,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(sp);t.setLineSpacing(dp(2),1);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;
    }
    private void section(String name){TextView title=text(name,18,INK,true);title.setPadding(0,dp(22),0,dp(9));content.addView(title);}
    private LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(12),dp(12),dp(12),dp(12));c.setBackground(round(CARD,20));content.addView(c,new LinearLayout.LayoutParams(-1,-2));return c;}
    private void button(LinearLayout parent,String title,Runnable task){
        TextView b=text(title,15,0xff062d34,true);b.setGravity(Gravity.CENTER);b.setPadding(dp(12),dp(12),dp(12),dp(12));b.setBackground(round(ACCENT,15));b.setOnClickListener(v->task.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);lp.bottomMargin=dp(6);parent.addView(b,lp);
    }
    private void choices(LinearLayout parent,String label,String key,String[] values,String value){
        TextView title=text(label,14,MUTED,true);title.setPadding(0,dp(9),0,dp(5));parent.addView(title);
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER);parent.addView(r);
        ArrayList<TextView> buttons=new ArrayList<>();
        for(String item:values){
            TextView b=text(item,14,item.equals(value)?0xff062d34:INK,true);b.setGravity(Gravity.CENTER);b.setPadding(dp(2),dp(11),dp(2),dp(11));b.setBackground(round(item.equals(value)?ACCENT:0xff253849,13));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),dp(6));r.addView(b,lp);buttons.add(b);
            b.setOnClickListener(v->{prefs.set(key,item);for(TextView t:buttons){boolean chosen=t==b;t.setBackground(round(chosen?ACCENT:0xff253849,13));t.setTextColor(chosen?0xff062d34:INK);}updateDemo();});
        }
    }
    private void slider(LinearLayout parent,String title,String key,int min,int max,int val,String suffix){
        TextView t=text(title+"   "+val+suffix,14,INK,true);t.setPadding(0,dp(10),0,0);parent.addView(t);
        SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(val-min);s.setContentDescription(title);parent.addView(s);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int value,boolean user){if(user){int n=min+value;prefs.set(key,n);t.setText(title+"   "+n+suffix);updateDemo();}}
            public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}
        });
    }
    private void toggle(LinearLayout parent,String name,String key,boolean initial){
        Switch s=new Switch(this);s.setText(name);s.setTextColor(INK);s.setTextSize(15);s.setChecked(prefs.get(key,initial));s.setPadding(0,dp(9),0,dp(9));
        s.setOnCheckedChangeListener((v,on)->{prefs.set(key,on);updateDemo();});parent.addView(s,new LinearLayout.LayoutParams(-1,-2));
    }
}
