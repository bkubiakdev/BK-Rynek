package pl.bkubiak.bkrynek.market;

import org.junit.jupiter.api.Test;
import pl.bkubiak.bkrynek.client.gui.MarketDisplayNames;
import static org.junit.jupiter.api.Assertions.*;

class DisplayNameTest {
    @Test void removesFormattingButKeepsRealDigits() {
        assertEquals("Anarchiczne spodnie", MarketDisplayNames.plain("§4Anarchiczne spodnie"));
        assertEquals("4 Anarchiczne spodnie", MarketDisplayNames.plain("4 Anarchiczne spodnie"));
    }
    @Test void minestarGlyphsStayReadable() {
        assertEquals("piłka plażowa", MarketDisplayNames.plain("§lᴘ§lɪ§lᴌ§lᴋ§lᴀ §lᴘʟᴀżᴏᴡᴀ"));
        assertEquals("miecz aresa *11", MarketDisplayNames.plain("§lᴍɪᴇᴄᴢ ᴀʀᴇꜱᴀ §6★§l11"));
    }
    @Test void handlesHexAndMissingNames() {
        assertEquals("Diament", MarketDisplayNames.plain("§x§F§F§0§0§0§0Diament"));
        assertEquals("", MarketDisplayNames.plain(null));
    }
}
