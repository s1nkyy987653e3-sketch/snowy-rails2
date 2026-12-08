import com.snowyrails.client.AuroraMath;

/** The mesh shares these endpoint fades between neighbouring aurora quads. */
public final class AuroraMathTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(AuroraMath.endFade(0.0F) == 0.0F, "left end must be transparent");
        check(AuroraMath.endFade(1.0F) == 0.0F, "right end must be transparent");
        check(AuroraMath.endFade(-1.0F) == 0.0F && AuroraMath.endFade(2.0F) == 0.0F,
                "positions beyond the ribbon must remain transparent");
        float previous = 0.0F;
        for (int i = 1; i <= 14; i++) {
            float left = AuroraMath.endFade(i / 28.0F);
            float right = AuroraMath.endFade((28 - i) / 28.0F);
            check(left >= previous, "left edge does not fade monotonically");
            check(Math.abs(left - right) < 0.00001F, "ribbon end fades are not symmetric");
            check(left >= 0.0F && left <= 1.0F, "fade out of range");
            previous = left;
        }
        check(AuroraMath.endFade(1.0F / 28.0F) < 0.1F, "first segment is too bright");
        check(AuroraMath.endFade(0.5F) == 1.0F, "centre must retain its brightness");
        System.out.println("Aurora endpoint fade invariants passed.");
    }
}
