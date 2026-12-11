package tekxit.turtlelens;

/** ComputerCraft's 16 default colours, for turning a picture into monitor.blit() rows. */
public final class Palette {

    private static final int[] RGB = {
        0xF0F0F0, 0xF2B233, 0xE57FD8, 0x99B2F2, 0xDEDE6C, 0x7FCC19, 0xF2B2CC, 0x4C4C4C,
        0x999999, 0x4C99B2, 0xB266E5, 0x3366CC, 0x7F664C, 0x57A64E, 0xCC4C4C, 0x111111,
    };
    private static final String HEX = "0123456789abcdef";

    private Palette() {
    }

    /** The blit character ("0".."f") of the CC colour closest to rgb. */
    public static char nearest(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        int best = 0;
        long bestD = Long.MAX_VALUE;
        for (int i = 0; i < RGB.length; i++) {
            int cr = (RGB[i] >> 16) & 255, cg = (RGB[i] >> 8) & 255, cb = RGB[i] & 255;
            // weighted distance, roughly how the eye sees it
            long d = 3L * (r - cr) * (r - cr) + 4L * (g - cg) * (g - cg) + 2L * (b - cb) * (b - cb);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return HEX.charAt(best);
    }
}
