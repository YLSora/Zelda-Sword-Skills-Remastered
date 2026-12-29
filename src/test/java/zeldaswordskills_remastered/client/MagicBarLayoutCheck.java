package zeldaswordskills_remastered.client;

import zeldaswordskills_remastered.config.MagicBarPosition;
import zeldaswordskills_remastered.config.MagicBarTextMode;

/** Headless verification for magic bar preset anchors, custom drag ratios, resize math, and overlap dodging. */
public final class MagicBarLayoutCheck {
    private MagicBarLayoutCheck() {
    }

    public static void main(String[] args) {
        verifyPresets();
        verifyTextPlacementOffsets();
        verifyCustomRoundTripAndClamping();
        verifyResizeMathAndHandlePlacement();
        verifyCombatPanelAndControlPanelDodging();
        System.out.println("MagicBarLayoutCheck passed.");
    }

    private static void verifyPresets() {
        int sw = 640;
        int sh = 360;
        int w = MagicBarLayout.BASE_WIDTH;
        int h = MagicBarLayout.BASE_HEIGHT;

        MagicBarLayout.Rect topLeft = MagicBarLayout.resolve(MagicBarPosition.TOP_LEFT, 0.5, 0.5, 1.0, sw, sh, 49);
        require(topLeft.x() == 10 && topLeft.y() == 10 && topLeft.width() == w && topLeft.height() == h,
                "TOP_LEFT mismatch: " + topLeft);

        MagicBarLayout.Rect topRight = MagicBarLayout.resolve(MagicBarPosition.TOP_RIGHT, 0.0, 0.0, 1.0, sw, sh, 49);
        require(topRight.x() == sw - 10 - w && topRight.y() == 10, "TOP_RIGHT mismatch: " + topRight);

        MagicBarLayout.Rect bottomLeft = MagicBarLayout.resolve(MagicBarPosition.BOTTOM_LEFT, 0.0, 0.0, 1.0, sw, sh, 49);
        require(bottomLeft.x() == 10 && bottomLeft.y() == sh - 10 - h, "BOTTOM_LEFT mismatch: " + bottomLeft);

        MagicBarLayout.Rect bottomRight = MagicBarLayout.resolve(MagicBarPosition.BOTTOM_RIGHT, 0.0, 0.0, 1.0, sw, sh, 49);
        require(bottomRight.x() == sw - 10 - w && bottomRight.y() == sh - 10 - h, "BOTTOM_RIGHT mismatch: " + bottomRight);

        MagicBarLayout.Rect topCenter = MagicBarLayout.resolve(MagicBarPosition.TOP_CENTER, 0.0, 0.0, 1.0, sw, sh, 49);
        require(topCenter.x() == (sw - w) / 2 && topCenter.y() == 10, "TOP_CENTER mismatch: " + topCenter);

        // Above hunger on land (rightHeight = 49 -> food top is sh - 39)
        MagicBarLayout.Rect aboveHunger = MagicBarLayout.resolve(MagicBarPosition.ABOVE_HUNGER, 0.0, 0.0, 1.0, sw, sh, 49);
        require(aboveHunger.x() == sw / 2 + 10, "ABOVE_HUNGER 1.0x should align left to hunger bar (+10): " + aboveHunger);
        require(aboveHunger.bottom() == sh - 39 - MagicBarLayout.ABOVE_HUNGER_GAP,
                "ABOVE_HUNGER should sit cleanly above hunger icons: " + aboveHunger);

        // Above hunger underwater (rightHeight = 59 -> air bubbles top is sh - 49)
        MagicBarLayout.Rect underwater = MagicBarLayout.resolve(MagicBarPosition.ABOVE_HUNGER, 0.0, 0.0, 1.0, sw, sh, 59);
        require(underwater.bottom() == sh - 49 - MagicBarLayout.ABOVE_HUNGER_GAP,
                "ABOVE_HUNGER underwater should lift above air bubbles: " + underwater);

        // Smaller bar (0.7x = 74px <= 81px hunger bar) right-aligns to hunger bar right edge (+91)
        MagicBarLayout.Rect smallHunger = MagicBarLayout.resolve(MagicBarPosition.ABOVE_HUNGER, 0.0, 0.0, 0.7, sw, sh, 49);
        require(smallHunger.right() == sw / 2 + 91,
                "ABOVE_HUNGER narrow scale should right-align with hunger bar (+91): " + smallHunger);
    }

    private static void verifyTextPlacementOffsets() {
        require(MagicBarLayout.barOffsetY(MagicBarTextMode.BELOW) == 0, "BELOW bar offset should be 0");
        require(MagicBarLayout.textOffsetY(MagicBarTextMode.BELOW) == MagicBarLayout.BAR_HEIGHT + MagicBarLayout.LABEL_GAP,
                "BELOW text offset should sit below the bar");
        require(MagicBarLayout.textOffsetY(MagicBarTextMode.ABOVE) == 0, "ABOVE text offset should be 0");
        require(MagicBarLayout.barOffsetY(MagicBarTextMode.ABOVE) == MagicBarLayout.LABEL_HEIGHT + MagicBarLayout.LABEL_GAP,
                "ABOVE bar offset should sit below the text");
        require(MagicBarTextMode.BELOW.next() == MagicBarTextMode.ABOVE
                        && MagicBarTextMode.ABOVE.next() == MagicBarTextMode.BELOW,
                "MagicBarTextMode should cycle cleanly between BELOW and ABOVE");
    }

    private static void verifyCustomRoundTripAndClamping() {
        int sw = 640;
        int sh = 360;
        double scale = 1.35;
        int w = MagicBarLayout.scaledWidth(scale);
        int h = MagicBarLayout.scaledHeight(scale);

        for (int targetX : new int[]{0, 17, 250, sw - w}) {
            for (int targetY : new int[]{0, 42, 180, sh - h}) {
                double rx = MagicBarLayout.toCustomX(targetX, w, sw);
                double ry = MagicBarLayout.toCustomY(targetY, h, sh);
                MagicBarLayout.Rect resolved = MagicBarLayout.resolve(MagicBarPosition.CUSTOM, rx, ry, scale, sw, sh, 49);
                require(resolved.x() == targetX && resolved.y() == targetY,
                        "Custom ratio round-trip failed for (" + targetX + "," + targetY + ") -> " + resolved);
            }
        }

        // Out-of-range ratios and scales must clamp safely inside viewport
        MagicBarLayout.Rect clamped = MagicBarLayout.resolve(MagicBarPosition.CUSTOM, 5.0, -3.0, 99.0, 320, 200, 49);
        require(clamped.width() == MagicBarLayout.scaledWidth(MagicBarLayout.MAX_SCALE), "Scale max clamp failed");
        require(clamped.x() >= 0 && clamped.right() <= 320 && clamped.y() == 0, "Viewport clamp failed: " + clamped);
    }

    private static void verifyResizeMathAndHandlePlacement() {
        // Diagonal drag matching aspect ratio (53, 10) should increase scale by exactly +0.50
        float grown = MagicBarLayout.resizeScaleFromDrag(1.0, 53.0, 10.0);
        require(Math.abs(grown - 1.5F) < 1.0E-4F, "Diagonal resize expected 1.5, got " + grown);

        // Reverse drag (-53, -10) should shrink back to 0.50 (MIN_SCALE)
        float shrunk = MagicBarLayout.resizeScaleFromDrag(1.0, -53.0, -10.0);
        require(Math.abs(shrunk - 0.5F) < 1.0E-4F, "Shrink resize expected 0.5, got " + shrunk);

        // Extreme drag clamps to [MIN_SCALE, MAX_SCALE]
        require(MagicBarLayout.resizeScaleFromDrag(1.0, 1000.0, 1000.0) == (float) MagicBarLayout.MAX_SCALE,
                "Upper resize clamp failed");
        require(MagicBarLayout.resizeScaleFromDrag(1.0, -1000.0, -1000.0) == (float) MagicBarLayout.MIN_SCALE,
                "Lower resize clamp failed");

        // Handle follows bottom-right corner and stays fully inside viewport even at bottom-right edge
        MagicBarLayout.Rect flushCorner = MagicBarLayout.resolve(MagicBarPosition.CUSTOM, 1.0, 1.0, 1.0, 640, 360, 49);
        MagicBarLayout.Rect handle = MagicBarLayout.resizeHandle(flushCorner, 640, 360);
        require(handle.x() >= 0 && handle.y() >= 0 && handle.right() <= 640 && handle.bottom() <= 360,
                "Corner handle clipped offscreen: " + handle);
        require(handle.right() == 640 && handle.bottom() == 360,
                "Flush bottom-right corner handle should pin cleanly inside corner: " + handle);
    }

    private static void verifyCombatPanelAndControlPanelDodging() {
        int sw = 640;
        int sh = 360;
        int panelWidth = 240;
        int panelLeft = (sw - panelWidth) / 2;

        // TOP_LEFT on wide screen does not overlap top-center combat panel
        MagicBarLayout.Rect topLeft = MagicBarLayout.resolve(MagicBarPosition.TOP_LEFT, 0, 0, 1.0, sw, sh, 49);
        require(MagicBarLayout.combatPanelTopY(topLeft, panelLeft, panelWidth) == MagicBarLayout.EDGE_PADDING,
                "Wide TOP_LEFT should not push combat panel down");

        // TOP_CENTER must push combat panel cleanly below the magic bar
        MagicBarLayout.Rect topCenter = MagicBarLayout.resolve(MagicBarPosition.TOP_CENTER, 0, 0, 1.5, sw, sh, 49);
        int shiftedY = MagicBarLayout.combatPanelTopY(topCenter, panelLeft, panelWidth);
        require(shiftedY >= topCenter.bottom() + 6, "TOP_CENTER must push combat panel below bar: " + shiftedY);

        // BOTTOM_RIGHT and ABOVE_HUNGER must leave combat panel at top padding
        MagicBarLayout.Rect bottomRight = MagicBarLayout.resolve(MagicBarPosition.BOTTOM_RIGHT, 0, 0, 1.0, sw, sh, 49);
        require(MagicBarLayout.combatPanelTopY(bottomRight, panelLeft, panelWidth) == MagicBarLayout.EDGE_PADDING,
                "BOTTOM_RIGHT should not push combat panel down");

        // Control panel dodges a bar resting in the screen center
        int cpW = 276;
        int cpH = 122;
        int cpLeft = (sw - cpW) / 2;
        MagicBarLayout.Rect centeredBar = MagicBarLayout.resolve(MagicBarPosition.CUSTOM, 0.5, 0.5, 1.0, sw, sh, 49);
        int cpY = MagicBarLayout.controlPanelTopY(centeredBar, cpLeft, cpW, cpH, sh);
        MagicBarLayout.Rect panelRect = new MagicBarLayout.Rect(cpLeft, cpY, cpW, cpH);
        require(!panelRect.intersects(centeredBar, 0), "Control panel must dodge a center-placed magic bar");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
