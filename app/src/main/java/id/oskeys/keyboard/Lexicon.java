package id.oskeys.keyboard;

import java.util.*;
import java.util.regex.Pattern;

/** Small deterministic offline starter lexicon. Never learns or persists typed text. */
final class Lexicon {
    private static final String[] ID = ("aku kamu saya anda kita kami mereka dia ini itu yang dan atau dengan untuk dari pada di ke tidak iya ya juga bisa mau ada sudah belum nanti sekarang besok kemarin selamat pagi siang sore malam halo hai makasih terima kasih tolong maaf boleh bagus benar salah banget mungkin gimana bagaimana kenapa karena kalau jadi terus lagi sekali waktu hari rumah kerja sekolah teman makan minum tidur pergi datang lihat coba buat bikin main keyboard android aplikasi chat pesan semoga sampai jumpa apa siapa mana kapan dimana akan harus sedang sedangnya sudahnya oke baik jelas lebih banyak sedikit suka sama begitu seperti cepat lancar selesai mudah mantap keren").split(" ");
    private static final String[] EN = ("i you we they he she it the a an and or to of in is are am was were be been have has had do does did can could would should will not no yes hello hi hey thanks thank please sorry good morning afternoon evening night today tomorrow yesterday now later here there what when where why how who because if then this that these those my your our their me us him her them with for from by on at about just very really like love want need know think see look go come get make take give time work home friend message keyboard android app typing cool nice great okay right sure beautiful smooth welcome happy help fine done".split(" "));
    private static final Map<String,String> FIX = new HashMap<>();
    static {
        String[] pairs = {"teh:the","adn:and","hte:the","recieve:receive","thnaks:thanks","helo:hello","dont:don't","im:i'm","cant:can't","sampe:sampai","kmu:kamu","akuu:aku","sya:saya","bsa:bisa","makasi:makasih","trimakasih:terima kasih","gimna:gimana","krena:karena"};
        for(String p:pairs){String[] v=p.split(":",2); FIX.put(v[0],v[1]);}
    }
    private static final Pattern WORD = Pattern.compile("^[\\p{L}']+$");
    static String wordBefore(String s) {
        if(s==null||s.isEmpty()) return "";
        int end=s.length(), start=end;
        while(start>0 && (Character.isLetter(s.charAt(start-1)) || s.charAt(start-1)=='\'')) start--;
        return s.substring(start,end);
    }
    static List<String> suggestions(String raw,String lang) {
        String word=raw==null?"":raw.toLowerCase(Locale.ROOT);
        LinkedHashSet<String> out=new LinkedHashSet<>();
        if(word.isEmpty()) {
            Collections.addAll(out, "EN".equals(lang)?new String[]{"I","The","You"}:new String[]{"Aku","Kamu","Yang"});
        } else if(word.length()<=32 && WORD.matcher(word).matches()) {
            String fix=correction(word,lang);
            if(fix!=null) out.add(caseLike(raw,fix));
            out.add(raw);
            if(!"EN".equals(lang)) addPrefix(out,ID,word,raw);
            if(!"ID".equals(lang)) addPrefix(out,EN,word,raw);
        }
        List<String> result=new ArrayList<>(out);
        return result.subList(0,Math.min(3,result.size()));
    }
    static String correction(String raw,String lang) {
        if(raw==null||raw.length()<2||raw.length()>24||!WORD.matcher(raw).matches()) return null;
        String w=raw.toLowerCase(Locale.ROOT);
        if ("Auto".equals(lang) && ("teh".equals(w) || "im".equals(w))) return null;
        String replacement=FIX.get(w);
        if(replacement==null) return null;
        boolean english = Arrays.asList("teh","adn","hte","recieve","thnaks","helo","dont","im","cant").contains(w);
        if(("EN".equals(lang)&&!english)||("ID".equals(lang)&&english))return null;
        return caseLike(raw,replacement);
    }
    private static void addPrefix(Set<String> out,String[] words,String w,String raw) {
        for(String candidate:words) {
            if(out.size()>=3)return;
            if(candidate.startsWith(w)&&!candidate.equals(w))out.add(caseLike(raw,candidate));
        }
    }
    private static String caseLike(String raw,String replacement) {
        if(raw.isEmpty()||replacement.isEmpty())return replacement;
        if(raw.length()>1 && raw.equals(raw.toUpperCase(Locale.ROOT)))return replacement.toUpperCase(Locale.ROOT);
        if(Character.isUpperCase(raw.charAt(0)))return Character.toUpperCase(replacement.charAt(0))+replacement.substring(1);
        return replacement;
    }
}
