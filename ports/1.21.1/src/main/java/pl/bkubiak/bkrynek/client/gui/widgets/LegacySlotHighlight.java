package pl.bkubiak.bkrynek.client.gui.widgets;
import net.minecraft.client.gui.DrawContext;
public final class LegacySlotHighlight {
    public static void drawRoundedRect(DrawContext context, int x, int y, int w, int h, int r, int color) {
        context.fill(x + r, y, x + w - r, y + h, color);
        context.fill(x, y + r, x + w, y + h - r, color);

        drawCircleQuarter(context, x + r, y + r, r, 0, color);
        drawCircleQuarter(context, x + w - r, y + r, r, 1, color);
        drawCircleQuarter(context, x + r, y + h - r, r, 2, color);
        drawCircleQuarter(context, x + w - r, y + h - r, r, 3, color);
    }

    public static void drawRoundedRectOutline(DrawContext context, int x, int y, int w, int h, int r, int color) {
        context.fill(x + r, y, x + w - r, y + 1, color);
        context.fill(x + r, y + h - 1, x + w - r, y + h, color);
        context.fill(x, y + r, x + 1, y + h - r, color);
        context.fill(x + w - 1, y + r, x + w, y + h - r, color);

        drawCircleQuarterOutline(context, x + r, y + r, r, 0, color);
        drawCircleQuarterOutline(context, x + w - r, y + r, r, 1, color);
        drawCircleQuarterOutline(context, x + r, y + h - r, r, 2, color);
        drawCircleQuarterOutline(context, x + w - r, y + h - r, r, 3, color);
    }

    public static void drawCircleQuarter(DrawContext context, int centerX, int centerY, int radius, int quarter,
            int color) {
        int r2 = radius * radius;
        for (int i = 1; i <= radius; i++) {
            for (int j = 1; j <= radius; j++) {
                if (i * i + j * j < r2) {
                    drawCornerPixelSimple(context, centerX, centerY, i, j, quarter, color);
                }
            }
        }
    }

    public static void drawCircleQuarterOutline(DrawContext context, int centerX, int centerY, int radius, int quarter,
            int color) {
        int r2 = radius * radius;
        for (int i = 0; i <= radius; i++) {
            int j = (int) Math.round(Math.sqrt(Math.max(0, r2 - i * i)));
            if (i <= radius && j <= radius) {
                drawCornerPixelSimple(context, centerX, centerY, i, j, quarter, color);
                drawCornerPixelSimple(context, centerX, centerY, j, i, quarter, color);
            }
        }
    }

    private static void drawCornerPixelSimple(DrawContext context, int cx, int cy, int dx, int dy, int q, int c) {
        int px = 0, py = 0;
        if (q == 0) {
            px = cx - dx;
            py = cy - dy;
        } else if (q == 1) {
            px = cx + dx - 1;
            py = cy - dy;
        } else if (q == 2) {
            px = cx - dx;
            py = cy + dy - 1;
        } else if (q == 3) {
            px = cx + dx - 1;
            py = cy + dy - 1;
        }
        context.fill(px, py, px + 1, py + 1, c);
    }

}
