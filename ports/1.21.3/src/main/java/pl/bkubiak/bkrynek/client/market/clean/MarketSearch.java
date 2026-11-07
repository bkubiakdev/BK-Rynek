package pl.bkubiak.bkrynek.client.market.clean;

import java.text.Normalizer;
import java.util.Locale;

public final class MarketSearch {
    private MarketSearch() {}

    public static String normalize(String text) {
        if (text == null) return "";
        String readable = ItemStackExtractor.toReadablePlain(
                text.replaceAll("&(?=[0-9A-FK-ORXa-fk-orx])", "\u00a7"));
        return Normalizer.normalize(readable, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replace('\u0142', 'l').replace('\u0141', 'L')
                .replace('\u202f', ' ').replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }

    public static boolean matches(String name, String material, String query) {
        String normalizedQuery = normalize(query);
        return normalizedQuery.isEmpty()
                || normalize(name).contains(normalizedQuery)
                || normalize(material).contains(normalizedQuery);
    }
}
