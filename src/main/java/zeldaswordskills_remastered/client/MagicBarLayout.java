package zeldaswordskills_remastered.client;

import zeldaswordskills_remastered.config.MagicBarPosition;
import zeldaswordskills_remastered.config.MagicBarTextMode;

/**
 * Pure geometry calculations for placing, scaling, dragging, and resizing the magic bar HUD.
 * Keeps no Minecraft UI or entity dependencies so it can be verified headlessly.
 */
public final class MagicBarLayout {
    public static final int BAR_INNER_WIDTH = 100;
    public static final int BAR_WIDTH = BAR_INNER_WIDTH + 6;
    public static final int BAR_HEIGHT = 9;
    public static final int LABEL_GAP = 2;
    public static final int LABEL_HEIGHT = 9;
    public static final int BASE_WIDTH = BAR_WIDTH;
    public static final int BASE_HEIGHT = BAR_HEIGHT + LABEL_GAP + LABEL_HEIGHT;
    public static final int EDGE_PADDING = 10;
    public static final int DEFAULT_RIGHT_HEIGHT = 49;
    public static final int ABOVE_HUNGER_GAP = 2;
    public static final int HANDLE_SIZE = 12;
    public static final int HANDLE_INSET = 3;
    public static final double MIN_SCALE = 0.5D;
    public static final double MAX_SCALE = 2.5D;

    private static final double BASE_DIAGONAL_SQ = (double) BASE_WIDTH * BASE_WIDTH + (double) BASE_HEIGHT * BASE_HEIGHT;

    private MagicBarLayout() {
    }

    public record Rect(int x, int y, int width, int height) {
        public int right() {
            return x + width;
        }

        public int bottom() {
            return y + height;
        }

        public boolean contains(double px, double py) {
            return px >= x && px < right() && py >= y && py < bottom();
        }

        public boolean intersects(Rect other, int margin) {
            return x - margin < other.right() && right() + margin > other.x
                    && y - margin < other.bottom() && bottom() + margin > other.y;
        }
    }

    public static MagicBarTextMode safeTextMode(MagicBarTextMode textMode) {
        return textMode == null ? MagicBarTextMode.BELOW : textMode;
    }

    /** Local unscaled Y offset of the magic bar sprite inside the bounding box. */
    public static int barOffsetY(MagicBarTextMode textMode) {
        return safeTextMode(textMode) == MagicBarTextMode.ABOVE ? LABEL_HEIGHT + LABEL_GAP : 0;
    }

    /** Local unscaled Y offset of the numeric label inside the bounding box. */
    public static int textOffsetY(MagicBarTextMode textMode) {
        return safeTextMode(textMode) == MagicBarTextMode.ABOVE ? 0 : BAR_HEIGHT + LABEL_GAP;
    }

    public static float clampScale(double scale) {
        if (!Double.isFinite(scale)) return 1.0F;
        return (float) Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
    }

    public static double clampRatio(double ratio) {
        if (!Double.isFinite(ratio)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, ratio));
    }

    public static int scaledWidth(double scale) {
        return Math.max(1, Math.round(BASE_WIDTH * clampScale(scale)));
    }

    public static int scaledHeight(double scale) {
        return Math.max(1, Math.round(BASE_HEIGHT * clampScale(scale)));
    }

    public static Rect resolve(MagicBarPosition position, double customX, double customY, double scale,
                               int screenWidth, int screenHeight, int forgeRightHeight) {
        MagicBarPosition effective = position == null ? MagicBarPosition.TOP_LEFT : position;
        int w = scaledWidth(scale);
        int h = scaledHeight(scale);
        int maxX = Math.max(0, screenWidth - w);
        int maxY = Math.max(0, screenHeight - h);

        int x;
        int y;
        switch (effective) {
            case TOP_LEFT -> {
                x = EDGE_PADDING;
                y = EDGE_PADDING;
            }
            case TOP_RIGHT -> {
                x = screenWidth - EDGE_PADDING - w;
                y = EDGE_PADDING;
            }
            case BOTTOM_LEFT -> {
                x = EDGE_PADDING;
                y = screenHeight - EDGE_PADDING - h;
            }
            case BOTTOM_RIGHT -> {
                x = screenWidth - EDGE_PADDING - w;
                y = screenHeight - EDGE_PADDING - h;
            }
            case TOP_CENTER -> {
                x = (screenWidth - w) / 2;
                y = EDGE_PADDING;
            }
            case ABOVE_HUNGER -> {
                // Align to the vanilla right status column (width/2 + 10 .. width/2 + 91).
                // When narrower than the hunger bar, align flush right like hunger/air icons;
                // when wider, lock the left edge at +10 so it never overlaps hearts, armor, or XP level.
                int hungerLeft = screenWidth / 2 + 10;
                int hungerRight = screenWidth / 2 + 91;
                x = Math.max(hungerLeft, hungerRight - w);
                int rightStackTop = screenHeight - (Math.max(forgeRightHeight, DEFAULT_RIGHT_HEIGHT) - 10);
                y = rightStackTop - ABOVE_HUNGER_GAP - h;
            }
            case CUSTOM -> {
                x = (int) Math.round(clampRatio(customX) * maxX);
                y = (int) Math.round(clampRatio(customY) * maxY);
            }
            default -> {
                x = EDGE_PADDING;
                y = EDGE_PADDING;
            }
        }
        return new Rect(clampInt(x, 0, maxX), clampInt(y, 0, maxY), w, h);
    }

    public static double toCustomX(int pixelX, int scaledWidth, int screenWidth) {
        int maxX = Math.max(0, screenWidth - scaledWidth);
        if (maxX <= 0) return 0.0D;
        return clampRatio((double) clampInt(pixelX, 0, maxX) / maxX);
    }

    public static double toCustomY(int pixelY, int scaledHeight, int screenHeight) {
        int maxY = Math.max(0, screenHeight - scaledHeight);
        if (maxY <= 0) return 0.0D;
        return clampRatio((double) clampInt(pixelY, 0, maxY) / maxY);
    }

    /**
     * Places the bottom-right resize icon at the bar's bottom-right corner while clamping it
     * fully inside the viewport so it stays visible and clickable even when the bar is at a corner.
     */
    public static Rect resizeHandle(Rect barRect, int screenWidth, int screenHeight) {
        int maxX = Math.max(0, screenWidth - HANDLE_SIZE);
        int maxY = Math.max(0, screenHeight - HANDLE_SIZE);
        int hx = clampInt(barRect.right() - HANDLE_INSET, 0, maxX);
        int hy = clampInt(barRect.bottom() - HANDLE_INSET, 0, maxY);
        return new Rect(hx, hy, HANDLE_SIZE, HANDLE_SIZE);
    }

    /**
     * Computes a smooth scale update from a resize-handle drag delta using least-squares projection
     * onto the bar's aspect-ratio diagonal so diagonal and horizontal drags track the cursor 1:1.
     */
    public static float resizeScaleFromDrag(double startScale, double deltaX, double deltaY) {
        double deltaScale = (deltaX * BASE_WIDTH + deltaY * BASE_HEIGHT) / BASE_DIAGONAL_SQ;
        return clampScale(startScale + deltaScale);
    }

    /**
     * Computes the Y origin for the top-center combat status panels so they never overlap a magic bar
     * positioned in the top band (such as TOP_CENTER, narrow-screen TOP_LEFT/TOP_RIGHT, or CUSTOM).
     */
    public static int combatPanelTopY(Rect magicBar, int panelLeft, int panelWidth) {
        if (magicBar == null) return EDGE_PADDING;
        boolean horizontalOverlap = magicBar.x() < panelLeft + panelWidth + 4
                && magicBar.right() > panelLeft - 4;
        boolean occupiesTopBand = magicBar.y() <= EDGE_PADDING + 24;
        if (horizontalOverlap && occupiesTopBand) {
            return Math.max(EDGE_PADDING, magicBar.bottom() + 6);
        }
        return EDGE_PADDING;
    }

    /**
     * Chooses a control-panel Y position that avoids overlapping the resting magic bar.
     */
    public static int controlPanelTopY(Rect barRect, int panelLeft, int panelWidth, int panelHeight, int screenHeight) {
        int maxPanelY = Math.max(4, screenHeight - panelHeight - 4);
        int preferredY = clampInt((screenHeight - 36 - panelHeight) / 2, 34, maxPanelY);
        if (barRect == null) return preferredY;
        Rect centerPanel = new Rect(panelLeft, preferredY, panelWidth, panelHeight);
        if (!centerPanel.intersects(barRect, 6)) return preferredY;

        int barCenterY = barRect.y() + barRect.height() / 2;
        if (barCenterY >= screenHeight / 2) {
            return clampInt(12, 4, maxPanelY);
        }
        return clampInt(screenHeight - panelHeight - 12, 4, maxPanelY);
    }

    private static int clampInt(int value, int min, int max) {
        if (max < min) return min;
        return Math.max(min, Math.min(max, value));
    }
}
