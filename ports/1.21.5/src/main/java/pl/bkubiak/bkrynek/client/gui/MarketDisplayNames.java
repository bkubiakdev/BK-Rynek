package pl.bkubiak.bkrynek.client.gui;

import pl.bkubiak.bkrynek.client.market.clean.ItemStackExtractor;

public final class MarketDisplayNames {
    private MarketDisplayNames() {}

    public static String plain(String raw) {
        return ItemStackExtractor.toReadablePlain(raw)
                .replace('\u1d0c', 'ł')
                .replace('★', '*');
    }
}
