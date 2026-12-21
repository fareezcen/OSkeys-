package id.oskeys.keyboard;
public final class LexiconTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        check(Lexicon.wordBefore("halo kam").equals("kam"), "word boundaries");
        check(Lexicon.wordBefore("hello ").isEmpty(), "space boundary");
        check(Lexicon.wordBefore("don't").equals("don't"), "apostrophe");
        check(Lexicon.suggestions("kam","ID").contains("kamu"), "ID completion");
        check(Lexicon.suggestions("hel","EN").contains("hello"), "EN completion");
        check("Hello".equals(Lexicon.correction("Helo","EN")), "case-aware correction");
        check("SAYA".equals(Lexicon.correction("SYA","ID")), "uppercase correction");
        check(Lexicon.correction("teh","Auto")==null, "protect ambiguous Indonesian term");
        check(Lexicon.correction("123","Auto")==null, "numeric");
        check(Lexicon.correction("sya","EN")==null, "language boundary");
        check(Lexicon.suggestions("hello","Auto").size()<=3, "bounded");
        check(Lexicon.suggestions("","Auto").size()==3, "starter suggestions");
        System.out.println("12 Lexicon assertions passed.");
    }
}
