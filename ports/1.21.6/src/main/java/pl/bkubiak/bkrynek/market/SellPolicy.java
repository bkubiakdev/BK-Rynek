package pl.bkubiak.bkrynek.market;
public final class SellPolicy {
    public static String command(String template,int quantity,double price){
        if(template==null||template.isBlank()||template.contains("\n")||template.contains("\r")||quantity<1||quantity>64||!Double.isFinite(price)||price<=0)throw new IllegalArgumentException("Nieprawidłowa sprzedaż");
        String amount=java.math.BigDecimal.valueOf(price).stripTrailingZeros().toPlainString();
        return template.replaceFirst("^/", "").replace("{quantity}",Integer.toString(quantity)).replace("{amount}",Integer.toString(quantity)).replace("{price}",amount);
    }
    public static double afterTax(double price,double percent){return price*(1-percent/100);}
}
