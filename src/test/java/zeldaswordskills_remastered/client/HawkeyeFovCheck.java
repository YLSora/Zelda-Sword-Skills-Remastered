package zeldaswordskills_remastered.client;

/** Checks Hawkeye Mask FOV zoom calculations without booting Minecraft or Forge. */
public final class HawkeyeFovCheck {
    private HawkeyeFovCheck() {}

    public static void main(String[] args) {
        // Full draw (20 ticks): vanilla bow already applies 0.85F, Hawkeye brings it to 0.40F.
        assertClose(HawkeyeFovHandler.computeFovModifier(0.85F, true, false, 20, true), 0.40F,
                "Full-draw vanilla bow with Hawkeye must reach 0.40F");
        assertClose(HawkeyeFovHandler.computeFovModifier(0.85F, true, false, 20, false), 0.85F,
                "Full-draw vanilla bow without Hawkeye must stay 0.85F");

        // Half draw (10 ticks): charge = 0.25 -> vanilla 1 - 0.0375 = 0.9625, Hawkeye 1 - 0.15 = 0.85.
        assertClose(HawkeyeFovHandler.computeFovModifier(0.9625F, true, false, 10, true), 0.85F,
                "Half-draw vanilla bow with Hawkeye must reach 0.85F");

        // Flying base FOV (1.1F): full draw vanilla passes 1.1 * 0.85 = 0.935, Hawkeye yields 1.1 * 0.40 = 0.44.
        assertClose(HawkeyeFovHandler.computeFovModifier(1.1F * 0.85F, true, false, 20, true), 1.1F * 0.40F,
                "Flying base FOV must scale proportionally under Hawkeye");

        // Hero's Bow does not receive vanilla Items.BOW zoom automatically, so baseFov = currentFov.
        assertClose(HawkeyeFovHandler.computeFovModifier(1.0F, false, true, 20, false), 0.85F,
                "Full-draw Hero's Bow without Hawkeye must apply 0.85F zoom");
        assertClose(HawkeyeFovHandler.computeFovModifier(1.0F, false, true, 20, true), 0.40F,
                "Full-draw Hero's Bow with Hawkeye must reach 0.40F");
        assertClose(HawkeyeFovHandler.computeFovModifier(1.0F, false, true, 10, true), 0.85F,
                "Half-draw Hero's Bow with Hawkeye must reach 0.85F");

        // Non-hero bow without Hawkeye stays unchanged; negative ticks clamp cleanly.
        assertClose(HawkeyeFovHandler.computeFovModifier(1.0F, false, false, 20, false), 1.0F,
                "Non-hero bow without Hawkeye must remain unchanged");
        assertClose(HawkeyeFovHandler.computeFovModifier(1.0F, false, true, -5, true), 1.0F,
                "Negative draw ticks must clamp to 0");

        System.out.println("Hawkeye FOV math checks passed.");
    }

    private static void assertClose(float actual, float expected, String message) {
        if (Math.abs(actual - expected) > 1.0E-4F) {
            throw new AssertionError(message + " (actual=" + actual + ", expected=" + expected + ")");
        }
    }
}
