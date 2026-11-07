package pl.bkubiak.bkrynek.client.market.clean;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class AnarchiaPetExpiry {
    private static final Pattern HEADER=Pattern.compile("(?:^|\\W)pet\\s+wygasnie\\s+za\\s*:");
    private static final Pattern DURATION=Pattern.compile("(?:(\\d+)\\s*d\\s*)?(?:(\\d+)\\s*h\\s*)?(?:(\\d+)\\s*m\\s*)?(?:(\\d+)\\s*s\\s*)?");
    private AnarchiaPetExpiry() {}
    private static String normalize(String line) {
        if(line==null)return "";
        return Normalizer.normalize(line.replaceAll("(?i)\u00a7[0-9a-fk-orx]", ""),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replace('\u00a0',' ').trim();
    }
    public static boolean isExpiryLine(String line) { return HEADER.matcher(normalize(line)).find(); }
    public static boolean meetsMinimum(Integer days,Integer minimum) {
        return minimum==null || minimum<=0 || days!=null && days>=minimum;
    }
    public static Integer daysLeft(String line) {
        String normalized=normalize(line);
        var header=HEADER.matcher(normalized);
        if(!header.find())return null;
        var duration=DURATION.matcher(normalized.substring(header.end()).trim());
        if(!duration.matches())return null;
        long seconds=0; boolean found=false;
        long[] units={86400,3600,60,1};
        try {
            for(int i=0;i<4;i++)if(duration.group(i+1)!=null){
                found=true;
                seconds=Math.addExact(seconds,Math.multiplyExact(Long.parseLong(duration.group(i+1)),units[i]));
            }
            long days=seconds/86400;
            return found && days<=Integer.MAX_VALUE ? (int)days : null;
        } catch(ArithmeticException|NumberFormatException invalid) {return null;}
    }
}
