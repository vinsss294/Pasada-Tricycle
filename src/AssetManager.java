import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** Loads PNG and GIF files from the project's assets folder. */
public class AssetManager {
    private final File assetDirectory;

    public AssetManager(String directory) {
        assetDirectory = findAssetDirectory(directory);
        if (assetDirectory == null) {
            System.err.println("ASSET ERROR: Cannot find the '" + directory + "' folder.");
            System.err.println("Open the project folder containing both 'src' and 'assets'.");
        } else {
            System.out.println("Assets loaded from: " + assetDirectory.getAbsolutePath());
        }
    }

    private File findAssetDirectory(String directory) {
        File current = new File(System.getProperty("user.dir")).getAbsoluteFile();
        for (int level = 0; level < 5 && current != null; level++, current = current.getParentFile()) {
            File direct = new File(current, directory);
            if (direct.isDirectory()) return direct;
            File[] children = current.listFiles(File::isDirectory);
            if (children != null) {
                for (File child : children) {
                    File nested = new File(child, directory);
                    if (nested.isDirectory()) return nested;
                }
            }
        }
        return null;
    }

    public Image loadImage(String fileName, boolean removeBackground) {
        if (assetDirectory == null) return null;
        File file = new File(assetDirectory, fileName);
        if (!file.isFile()) {
            System.err.println("Missing asset: " + file.getAbsolutePath());
            return null;
        }
        try {
            if (fileName.toLowerCase().endsWith(".gif")) {
                Image image = new ImageIcon(file.getAbsolutePath()).getImage();
                if (image.getWidth(null) <= 0 || image.getHeight(null) <= 0) {
                    System.err.println("Could not decode GIF: " + file.getAbsolutePath());
                    return null;
                }
                // Keep animated GIF playback intact; the game scales GIFs at draw time.
                return image;
            }
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                System.err.println("Could not decode image: " + file.getAbsolutePath());
                return null;
            }
            if (removeBackground && !containsTransparency(image)) {
                image = removeEdgeBackground(image);
            }
            if (removeBackground) {
                image = trimTransparentMargins(image);
            }
            return image;
        } catch (IOException | RuntimeException exception) {
            System.err.println("Could not load asset: " + file.getAbsolutePath());
            exception.printStackTrace();
            return null;
        }
    }


    /** Crops empty transparent borders so the vehicle artwork fills its display rectangle. */
    private BufferedImage trimTransparentMargins(BufferedImage source) {
        int minX = source.getWidth(), minY = source.getHeight();
        int maxX = -1, maxY = -1;
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                if (((source.getRGB(x, y) >>> 24) & 255) > 12) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) return source;
        int padding = 4;
        minX = Math.max(0, minX - padding);
        minY = Math.max(0, minY - padding);
        maxX = Math.min(source.getWidth() - 1, maxX + padding);
        maxY = Math.min(source.getHeight() - 1, maxY + padding);
        return source.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private boolean containsTransparency(BufferedImage image) {
        if (!image.getColorModel().hasAlpha()) return false;
        int sx = Math.max(1, image.getWidth() / 30), sy = Math.max(1, image.getHeight() / 30);
        for (int y = 0; y < image.getHeight(); y += sy)
            for (int x = 0; x < image.getWidth(); x += sx)
                if (((image.getRGB(x, y) >>> 24) & 255) < 245) return true;
        return false;
    }

    /** Removes only pale neutral pixels connected to the image edge (white/gray checkerboards). */
    private BufferedImage removeEdgeBackground(BufferedImage source) {
        int width = source.getWidth(), height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        int[] pixels = source.getRGB(0, 0, width, height, null, 0, width);
        boolean[] visited = new boolean[pixels.length];
        int[] queue = new int[pixels.length];
        int head = 0, tail = 0;
        for (int x = 0; x < width; x++) {
            tail = addIfBackground(x, pixels, visited, queue, tail);
            tail = addIfBackground((height - 1) * width + x, pixels, visited, queue, tail);
        }
        for (int y = 0; y < height; y++) {
            tail = addIfBackground(y * width, pixels, visited, queue, tail);
            tail = addIfBackground(y * width + width - 1, pixels, visited, queue, tail);
        }
        while (head < tail) {
            int i = queue[head++], x = i % width, y = i / width;
            if (x > 0) tail = addIfBackground(i - 1, pixels, visited, queue, tail);
            if (x + 1 < width) tail = addIfBackground(i + 1, pixels, visited, queue, tail);
            if (y > 0) tail = addIfBackground(i - width, pixels, visited, queue, tail);
            if (y + 1 < height) tail = addIfBackground(i + width, pixels, visited, queue, tail);
        }
        for (int i = 0; i < pixels.length; i++)
            result.setRGB(i % width, i / width, visited[i] ? 0 : pixels[i]);
        return result;
    }

    private int addIfBackground(int i, int[] pixels, boolean[] visited, int[] queue, int tail) {
        if (!visited[i] && isBackground(pixels[i])) {
            visited[i] = true;
            queue[tail++] = i;
        }
        return tail;
    }

    private boolean isBackground(int argb) {
        int a = (argb >>> 24) & 255;
        int r = (argb >>> 16) & 255, g = (argb >>> 8) & 255, b = argb & 255;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        return a < 10 || (min >= 185 && max - min <= 28);
    }
}
