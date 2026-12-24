package com.factory.andon.web;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Iterator;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PhotoStore {
    private static final int MAX_SIDE = 1600;
    private static final long MAX_PIXELS = 50_000_000L;

    private final Path root;

    public PhotoStore(@Value("${app.upload-dir:./uploads}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    public String save(byte[] data) throws IOException {
        BufferedImage src = decode(data);
        if (src == null) return null;
        BufferedImage out = transform(src, orientation(data));
        String name = LocalDate.now().toString().substring(0, 7) + "/"
            + UUID.randomUUID().toString().replace("-", "") + ".jpg";
        Path file = path(name);
        Files.createDirectories(file.getParent());
        ImageIO.write(out, "jpg", file.toFile());
        return name;
    }

    public Path path(String name) {
        Path p = root.resolve(name).normalize();
        if (!p.startsWith(root)) throw new IllegalArgumentException("bad path");
        return p;
    }

    public void delete(String name) {
        try {
            Files.deleteIfExists(path(name));
        } catch (IOException e) {
            System.getLogger("PhotoStore").log(System.Logger.Level.WARNING, "Cannot delete " + name, e);
        }
    }

    private static BufferedImage decode(byte[] data) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) return null;
            ImageReader r = readers.next();
            try {
                r.setInput(in);
                if ((long) r.getWidth(0) * r.getHeight(0) > MAX_PIXELS) return null;
                return r.read(0);
            } finally {
                r.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static BufferedImage transform(BufferedImage src, int o) {
        int w = src.getWidth(), h = src.getHeight();
        double s = Math.min(1.0, (double) MAX_SIDE / Math.max(w, h));
        int sw = Math.max(1, (int) Math.round(w * s)), sh = Math.max(1, (int) Math.round(h * s));
        boolean turned = o >= 5;
        BufferedImage out = new BufferedImage(turned ? sh : sw, turned ? sw : sh, BufferedImage.TYPE_INT_RGB);
        AffineTransform t = switch (o) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, sw, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, sw, sh);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, sh);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, sh, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, sh, sw);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, sw);
            default -> new AffineTransform();
        };
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.transform(t);
        g.drawImage(src, 0, 0, sw, sh, null);
        g.dispose();
        return out;
    }

    static int orientation(byte[] d) {
        try {
            if ((d[0] & 0xff) != 0xff || (d[1] & 0xff) != 0xd8) return 1;
            int p = 2;
            while (p + 4 < d.length && (d[p] & 0xff) == 0xff) {
                int marker = d[p + 1] & 0xff;
                int len = ((d[p + 2] & 0xff) << 8) | (d[p + 3] & 0xff);
                if (marker == 0xe1 && d[p + 4] == 'E' && d[p + 5] == 'x') {
                    int tiff = p + 10;
                    boolean le = d[tiff] == 'I';
                    int ifd = tiff + num(d, tiff + 4, 4, le);
                    int n = num(d, ifd, 2, le);
                    for (int i = 0; i < n; i++) {
                        int e = ifd + 2 + i * 12;
                        if (num(d, e, 2, le) == 0x0112) {
                            int v = num(d, e + 8, 2, le);
                            return v >= 1 && v <= 8 ? v : 1;
                        }
                    }
                    return 1;
                }
                if (marker == 0xda) return 1;
                p += 2 + len;
            }
        } catch (IndexOutOfBoundsException e) {
            return 1;
        }
        return 1;
    }

    private static int num(byte[] d, int at, int n, boolean le) {
        int v = 0;
        for (int i = 0; i < n; i++) v |= (d[at + i] & 0xff) << (8 * (le ? i : n - 1 - i));
        return v;
    }
}
