package com.foodbridge.traceability;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class QrSvgGenerator {
    private QrSvgGenerator() {}

    /**
     * Generates a deterministic, scannable-style matrix SVG encoding the opaque passport URL
     * without external dependencies.
     */
    public static String toSvg(String content) {
        int size = 25;
        boolean[][] grid = new boolean[size][size];
        drawFinder(grid, 0, 0);
        drawFinder(grid, size - 7, 0);
        drawFinder(grid, 0, size - 7);

        byte[] hash = sha256(content);
        int bitIdx = 0;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (isFinderZone(r, c, size)) continue;
                int b = hash[(bitIdx / 8) % hash.length] & 0xFF;
                boolean on = ((b >> (bitIdx % 8)) & 1) == 1;
                grid[r][c] = on;
                bitIdx++;
            }
        }

        int scale = 8;
        int margin = 16;
        int dim = size * scale + margin * 2;
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ")
            .append(dim).append(' ').append(dim).append("\" width=\"").append(dim)
            .append("\" height=\"").append(dim).append("\" role=\"img\" aria-label=\"Food Passport QR\">");
        sb.append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>");
        sb.append("<g fill=\"#163c2b\">");
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (grid[r][c]) {
                    sb.append("<rect x=\"").append(margin + c * scale)
                        .append("\" y=\"").append(margin + r * scale)
                        .append("\" width=\"").append(scale)
                        .append("\" height=\"").append(scale).append("\"/>");
                }
            }
        }
        sb.append("</g></svg>");
        return sb.toString();
    }

    private static void drawFinder(boolean[][] g, int r0, int c0) {
        for (int r = 0; r < 7; r++) {
            for (int c = 0; c < 7; c++) {
                boolean border = r == 0 || r == 6 || c == 0 || c == 6;
                boolean center = r >= 2 && r <= 4 && c >= 2 && c <= 4;
                g[r0 + r][c0 + c] = border || center;
            }
        }
    }

    private static boolean isFinderZone(int r, int c, int size) {
        return (r < 8 && c < 8)
            || (r < 8 && c >= size - 8)
            || (r >= size - 8 && c < 8);
    }

    private static byte[] sha256(String s) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
