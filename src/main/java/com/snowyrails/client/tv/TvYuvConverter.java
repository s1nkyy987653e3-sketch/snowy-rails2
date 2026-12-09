package com.snowyrails.client.tv;

/** Limited-range BT.601 conversion of JCodec's signed planar YUV samples. */
public final class TvYuvConverter {
    private TvYuvConverter() { }

    public static int[] toArgb(int width, int height, byte[] y, byte[] u, byte[] v,
                               int uWidth, int uHeight, int vWidth, int vHeight) {
        if (width <= 0 || height <= 0 || uWidth <= 0 || uHeight <= 0
                || vWidth <= 0 || vHeight <= 0
                || (long) width * height > y.length
                || (long) uWidth * uHeight > u.length || (long) vWidth * vHeight > v.length) {
            throw new IllegalArgumentException("Invalid YUV plane dimensions");
        }
        int[] result = new int[width * height];
        for (int row = 0; row < height; row++) {
            int uRow = (int) ((long) row * uHeight / height) * uWidth;
            int vRow = (int) ((long) row * vHeight / height) * vWidth;
            for (int col = 0; col < width; col++) {
                int c = y[row * width + col] + 112; // (signed sample + 128) - 16
                int cb = u[uRow + (int) ((long) col * uWidth / width)];
                int cr = v[vRow + (int) ((long) col * vWidth / width)];
                int r = clip((298 * c + 409 * cr + 128) >> 8);
                int g = clip((298 * c - 100 * cb - 208 * cr + 128) >> 8);
                int b = clip((298 * c + 516 * cb + 128) >> 8);
                result[row * width + col] = 0xff000000 | r << 16 | g << 8 | b;
            }
        }
        return result;
    }

    private static int clip(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
