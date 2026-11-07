package pl.bkubiak.bkrynek.core.scan;

import pl.bkubiak.bkrynek.core.config.*;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import java.util.*;
import java.util.regex.*;

public final class ScanEvaluator {
    private ScanEvaluator() {}
    public static ScanResult evaluate(ScanInput input, ServersConfig config, boolean isSumMode) {
        if (input == null || config == null || config.servers == null || input.stackSize <= 0) return ScanResult.noHighlight();
        ServerEntry server = config.servers.stream().filter(s -> Objects.equals(s.profileName, ClientPriceListManager.getActiveProfile())).findFirst().orElse(null);
        if (server == null) return ScanResult.noHighlight();
        try {
            Pattern pricePattern = Pattern.compile(server.loreRegex, Pattern.CASE_INSENSITIVE);
            if (pricePattern.matcher("").groupCount() < 1) return ScanResult.noHighlight();
            double price = -1;
            for (String line : input.loreLines) {
                Matcher matcher = pricePattern.matcher(line);
                if (matcher.find()) {
                    double parsed = parsePriceWithSuffix(matcher.group(1));
                    if (parsed >= 0) { price = parsed; break; }
                }
            }
            if (!Double.isFinite(price) || price < 0) return ScanResult.noHighlight();
            if (server.loreSellerRegex != null && !server.loreSellerRegex.isBlank()) {
                Pattern seller = Pattern.compile(server.loreSellerRegex, Pattern.CASE_INSENSITIVE);
                if (input.loreLines.stream().noneMatch(line -> seller.matcher(line).find())) return ScanResult.noHighlight();
            }
            Integer days = daysLeft(input.loreLines);
            PriceEntry match = ClientPriceListManager.findMatchingPriceEntry(input.noColorName, input.loreLines,
                input.materialId, input.enchantments, input.componentCount, input.customModelData, input.details == null ? days : new ItemDetails(false, days, input.details.dyeColor(), input.details.headTexture(), input.details.enchantments(), input.details.potions()));
            if (match == null) return ScanResult.noHighlight();
            boolean sum = match.unitMode == null ? isSumMode : !match.unitMode;
            double compared = sum ? price : price / input.stackSize;
            if (compared > match.maxPrice + 0.0001 || !Double.isFinite(match.maxPrice)) return ScanResult.noHighlight();
            if (sum && match.requiredCount != null && match.requiredCount > 0 && input.stackSize != match.requiredCount) return ScanResult.noHighlight();
            String color = compared < match.maxPrice - 0.0001 ? server.highlightColor : server.highlightColorStack;
            if (color == null || color.isBlank()) color = server.highlightColor;
            return new ScanResult(true, parseColor(color), price, match.maxPrice, match);
        } catch (IllegalArgumentException invalidConfig) {
            return ScanResult.noHighlight();
        }
    }
    static Integer daysLeft(List<String> lore) {
        for (String line : lore) {
            Matcher relative = Pattern.compile("(?iu)wyga[śs]nie\\s+za:\\s*(?:(\\d+)d)?\\s*(?:(\\d+)h)?").matcher(line);
            if (relative.find() && (relative.group(1) != null || relative.group(2) != null))
                return relative.group(1) == null ? 0 : Integer.parseInt(relative.group(1));
            Matcher date = Pattern.compile("(?iu)wyga[śs]nie:\\s*(\\d{2})-(\\d{2})-(\\d{4})").matcher(line);
            if (date.find()) {
                try {
                    var expiry = java.time.LocalDate.of(Integer.parseInt(date.group(3)), Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1))).atTime(23,59,59).atZone(java.time.ZoneId.systemDefault()).toInstant();
                    return (int) java.time.Duration.between(java.time.Instant.now(), expiry).toDays();
                } catch (java.time.DateTimeException ignored) { return null; }
            }
        }
        return null;
    }
    private static int parseColor(String value) {
        try { return 0xff000000 | (int) Long.parseLong(value.replace("#", ""), 16); }
        catch (RuntimeException invalid) { return 0xffffffff; }
    }
    public static double parsePriceWithSuffix(String raw) {
        if (raw == null) return -1;
        raw = raw.trim().replaceAll("[\\s\\u00A0\\u202F]+", "");
        if (raw.contains("(")) raw = raw.substring(0, raw.indexOf('('));
        String lower = raw.toLowerCase(Locale.ROOT);
        double multiplier = 1;
        if (lower.endsWith("mld") || lower.endsWith("b")) {
            multiplier = 1e9; raw = raw.substring(0, raw.length() - (lower.endsWith("mld") ? 3 : 1));
        } else if (lower.endsWith("t")) { multiplier = 1e12; raw = raw.substring(0, raw.length()-1); }
        else if (lower.endsWith("m")) { multiplier = 1e6; raw = raw.substring(0, raw.length()-1); }
        else if (lower.endsWith("k")) { multiplier = 1e3; raw = raw.substring(0, raw.length()-1); }
        String digits = raw.replaceAll("[^0-9.,]", "");
        int separator = Math.max(digits.lastIndexOf('.'), digits.lastIndexOf(','));
        if (separator >= 0) {
            int after = digits.length() - separator - 1;
            if (after > 0 && after <= 2) digits = digits.substring(0, separator).replaceAll("[.,]", "") + "." + digits.substring(separator+1);
            else digits = digits.replaceAll("[.,]", "");
        }
        try { double result = Double.parseDouble(digits) * multiplier; return Double.isFinite(result) ? result : -1; }
        catch (NumberFormatException invalid) { return -1; }
    }
}
