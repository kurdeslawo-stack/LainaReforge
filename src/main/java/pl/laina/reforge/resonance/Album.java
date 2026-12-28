package pl.laina.reforge.resonance;

import java.util.*;

/** One stable material+CMD key per exhibit. Stored order never depends on catalog order. */
final class Album {
    record Exhibit(String id,String type,String name,String model,String wiki) {
        String title(){return name.isBlank()?model.replace('_',' '):name;}
        boolean matches(String query){
            return query.isEmpty()||(id+" "+name+" "+model+" "+wiki).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
        }
    }
    enum Filter {
        ALL("Wszystkie"), MISSING("Brakujące"), FOUND("Odkryte"), MELTED("Przetopione");
        final String label;
        Filter(String label){this.label=label;}
        Filter next(){return values()[(ordinal()+1)%values().length];}
    }
    static final int PAGE=36;
    private final Set<String> seen=new TreeSet<>(),melted=new TreeSet<>();
    Album(List<String> stored){
        for(String key:stored){
            if(key.startsWith("+")){
                melted.add(key.substring(1));
                seen.add(key.substring(1));
            }else seen.add(key);
        }
    }
    boolean record(String id,boolean recycle){
        boolean discovered=seen.add(id);
        return (recycle&&melted.add(id))||discovered;
    }
    List<String> save(){return seen.stream().map(id->melted.contains(id)?"+"+id:id).toList();}
    boolean visible(String id,Filter filter){
        return switch(filter){
            case ALL -> true;
            case MISSING -> !seen.contains(id);
            case FOUND -> seen.contains(id);
            case MELTED -> melted.contains(id);
        };
    }
    static int pages(int total){return Math.max(1,(total+PAGE-1)/PAGE);}
    static String title(int found,int total){
        if(total>0&&found==total)return "Kustosz Lainy";
        if(found>=500)return "Archiwista";
        if(found>=100)return "Kolekcjoner";
        if(found>=10)return "Poszukiwacz";
        return "Odkrywca";
    }
}
