package pl.bkubiak.bkrynek.client.gui.widgets;

public final class Colors {

    private Colors() {
    }

    public static final int COLOR_OVERLAY = 0xAA000000;
    public static final int COLOR_PANEL_BG = 0xF20F0F0F;
    public static final int COLOR_PANEL_SHADOW = 0x60000000;
    public static final int COLOR_CARD_BG = 0xFF151515;

    public static final int COLOR_BORDER_OUTER = 0xFF222222;
    public static final int COLOR_BORDER_INNER = 0xFF333333;
    public static final int COLOR_BORDER_ACCENT = 0xFF444444;

    public static final int COLOR_HEADER_BG = 0xFF151515;
    public static final int COLOR_HEADER_LINE = 0xFF333333;

    public static final int TEXT_MAIN = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFFAAAAAA;
    public static final int TEXT_VERY_DIM = 0xFF666666;
    public static final int TEXT_PLACEHOLDER = 0xFF555555;

    public static final int COLOR_STATUS_ON = 0xFF44FF44;
    public static final int COLOR_STATUS_OFF = 0xFFFF4444;
    public static final int COLOR_STATUS_WARN = 0xFFFFFF55;

    public static final int COLOR_ACCENT = 0xFFFFFFFF;
    public static final int COLOR_ACCENT_GREEN = 0xFF00DD55;
    public static final int COLOR_ACCENT_BLUE = 0xFF5588FF;
    public static final int COLOR_ACCENT_ORANGE = 0xFFFFAA00;
    public static final int COLOR_ACCENT_CYAN = 0xFF55FFFF;

    public static final int COLOR_ROW_EVEN = 0x10FFFFFF;
    public static final int COLOR_ROW_ODD = 0x00000000;
    public static final int COLOR_ROW_HOVER = 0x40FFFFFF;
    public static final int COLOR_ROW_SELECTED = 0x60338855;
    public static final int COLOR_ROW_LINE = 0xFF1A1A1A;

    public static final int COLOR_BTN_BG = 0xFF121212;
    public static final int COLOR_BTN_BG_HOVER = 0xFF222222;
    public static final int COLOR_BTN_BORDER = 0xFF282828;

    public static final int COLOR_SCROLLBAR_BG = 0x30000000;
    public static final int COLOR_SCROLLBAR_THUMB = 0x80888888;
    public static final int COLOR_SCROLLBAR_THUMB_HOVER = 0xFFAAAAAA;

    public static final int COLOR_TRAFFIC_RED = 0xFFFF4444;
    public static final int COLOR_TRAFFIC_YELLOW = 0xFFFFFF44;
    public static final int COLOR_TRAFFIC_GREEN = 0xFF44FF44;

    public static int interpolate(int color1, int color2, float ratio) {
        float r = (1f - ratio) * ((color1 >> 16) & 0xFF) + ratio * ((color2 >> 16) & 0xFF);
        float g = (1f - ratio) * ((color1 >> 8) & 0xFF) + ratio * ((color2 >> 8) & 0xFF);
        float b = (1f - ratio) * (color1 & 0xFF) + ratio * (color2 & 0xFF);
        float a = (1f - ratio) * ((color1 >> 24) & 0xFF) + ratio * ((color2 >> 24) & 0xFF);

        return ((int) a << 24) | ((int) r << 16) | ((int) g << 8) | (int) b;
    }
}
