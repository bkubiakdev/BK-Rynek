package pl.bkubiak.bkrynek.client.market.clean;
public final class TextUtility { public static String formatMoney(double value) {
 if(value<1000)return String.valueOf((int)value);
 return String.format(java.util.Locale.ROOT,value<1000000?"%.2fk":"%.2fM",value/(value<1000000?1000:1000000));
} }