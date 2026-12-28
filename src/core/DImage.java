package core;

import processing.core.PApplet;
import processing.core.PImage;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
// TODO: comment this class

public class DImage {
    private PImage img;     // holds the pixels; its width and height are the image's size
    private ColorComponents2d channels;     // cached color channels, or null if they need to be recomputed

    public DImage(int width, int height) {
        img = new PImage(width, height);
    }

    public DImage(PImage img) {
        this.img = img;
    }

    public DImage(DImage frame) {
        this.img = new PImage(frame.getWidth(), frame.getHeight());
        this.img.loadPixels();
        System.arraycopy(frame.getColorPixelArray(), 0, this.img.pixels, 0, this.img.pixels.length);
        this.img.updatePixels();
    }

    public DImage(String filename) {
        try {
            BufferedImage img = ImageIO.read(new File(filename));
            if (img == null) {
                System.out.println("Failed to load image");
            }

            PImage newImg = new PImage(img.getWidth(), img.getHeight(), PImage.RGB);

            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int rgb = img.getRGB(x, y);
                    newImg.pixels[y * img.getWidth() + x] = rgb;
                }
            }

            newImg.updatePixels();

            this.img = newImg;
        } catch (IOException e) {
            System.out.println("Error loading image: " + e.getMessage());
            img = new PImage(100, 100);
        }
    }

    /***
     * Convert hsb color coordinates to rgb.  The values for hue, saturation and value must all be between 0 and 1.
     * @param hsb
     * @return
     */
    public static short[] HSBtoRGB(float[] hsb) {
        int rgb = Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]);
        short[] rgbvals = new short[3];
        rgbvals[0] = (short)((rgb >> 16) & 0xFF);
        rgbvals[1] = (short)((rgb >> 8) & 0xFF);
        rgbvals[2] = (short)(rgb & 0xFF);
        return rgbvals;
    }

    public static float[] RGBtoHSB(short[] rgb) {
        return RGBtoHSB(rgb[0], rgb[1], rgb[2]);
    }

    public static float[] RGBtoHSB(short r, short g, short b) {
        return Color.RGBtoHSB(r, g, b, null);
    }

    public int[] getColorPixelArray() {
        img.loadPixels();
        return img.pixels;
    }

    public int[][] getColorPixelGrid() {
        return convertTo2dArray( getColorPixelArray(), img.width, img.height );
    }

    public short[] getBWPixelArray() {
        return convertToShortGreyscale( getColorPixelArray() );
    }

    public short[][] getBWPixelGrid() {
        return convertTo2dArray( getBWPixelArray(), img.width, img.height );
    }

    /***
     * Set the image's pixels from a 1d array of colors.  The array must have exactly getWidth()*getHeight()
     * elements: a 1d array can't change the image's size (use a 2d array for that).
     */
    public void setPixels(int[] pixels) {
        check1dLength(pixels == null ? -1 : pixels.length, "setPixels(int[])");
        img.loadPixels();
        img.pixels = pixels.clone();
        img.updatePixels();
        channels = null;    // pixels changed, so any cached color channels are now out of date
    }

    /***
     * Set the image's pixels from a 2d array of colors (pixels[row][col]).  If the array is a different
     * size from the image, the image changes to the array's size.
     */
    public void setPixels(int[][] pixels) {
        checkRectangular(pixels, "pixels");
        resizeTo(pixels[0].length, pixels.length);

        img.loadPixels();
        DImage.fill1dArray(pixels, img.pixels);
        img.updatePixels();
        channels = null;    // pixels changed, so any cached color channels are now out of date
    }

    /***
     * Set the image to greyscale values (0-255) from a 1d array.  The array must have exactly
     * getWidth()*getHeight() elements: a 1d array can't change the image's size (use a 2d array for that).
     */
    public void setPixels(short[] pixels) {
        check1dLength(pixels == null ? -1 : pixels.length, "setPixels(short[])");
        int[] colorPixels = new int[pixels.length];
        fill1dArray(pixels, colorPixels);
        this.setPixels(colorPixels);
    }

    /***
     * Set the image to greyscale values (0-255) from a 2d array (pixels[row][col]).  If the array is a
     * different size from the image, the image changes to the array's size.
     */
    public void setPixels(short[][] pixels) {
        checkRectangular(pixels, "pixels");
        resizeTo(pixels[0].length, pixels.length);

        int[] colorPixels = new int[pixels.length*pixels[0].length];
        fill1dArray(pixels, colorPixels);
        this.setPixels(colorPixels);
    }

    // --- Size changes and checking the arrays students pass in -----------------------------------------------
    // Mistakes are reported with an explanation (IllegalArgumentException) rather than quietly worked around.

    /** If the image isn't already width x height, replace it with a blank image of that size. */
    private void resizeTo(int width, int height) {
        if (img.width != width || img.height != height) {
            img = new PImage(width, height);
            channels = null;
        }
    }

    private static String describeSize(int rows, int cols) {
        return rows + " rows x " + cols + " columns";
    }

    private void check1dLength(int length, String methodName) {
        if (length == -1) {
            throw new IllegalArgumentException(methodName + " was given null instead of an array.");
        }
        if (length != img.width * img.height) {
            throw new IllegalArgumentException(methodName + " was given an array of " + length + " pixels, but the image is " +
                    describeSize(img.height, img.width) + " = " + (img.width * img.height) + " pixels.  " +
                    "A 1d array can't change the image's size: to do that, use a 2d array with setPixels(...) or setColorChannels(...).");
        }
    }

    /** Make sure grid isn't null or empty and that every row has the same length. */
    private static void checkRectangular(short[][] grid, String name) {
        if (grid == null) throw new IllegalArgumentException("The " + name + " array is null.");
        int[] rowLengths = new int[grid.length];
        for (int r = 0; r < grid.length; r++) rowLengths[r] = (grid[r] == null) ? -1 : grid[r].length;
        checkRowLengths(rowLengths, name);
    }

    private static void checkRectangular(int[][] grid, String name) {
        if (grid == null) throw new IllegalArgumentException("The " + name + " array is null.");
        int[] rowLengths = new int[grid.length];
        for (int r = 0; r < grid.length; r++) rowLengths[r] = (grid[r] == null) ? -1 : grid[r].length;
        checkRowLengths(rowLengths, name);
    }

    private static void checkRowLengths(int[] rowLengths, String name) {
        if (rowLengths.length == 0 || rowLengths[0] <= 0) {
            throw new IllegalArgumentException("The " + name + " array is empty.  An image needs at least 1 row and 1 column.");
        }
        for (int r = 0; r < rowLengths.length; r++) {
            if (rowLengths[r] == -1) {
                throw new IllegalArgumentException("Row " + r + " of the " + name + " array is null.");
            }
            if (rowLengths[r] != rowLengths[0]) {
                throw new IllegalArgumentException("Every row of the " + name + " array must be the same length (an image is a rectangle), " +
                        "but row " + r + " has " + rowLengths[r] + " values and row 0 has " + rowLengths[0] + ".");
            }
        }
    }

    /** Make sure a single channel passed to set___Channel is valid and the same size as the image. */
    private void checkSingleChannel(short[][] channel, String name) {
        checkRectangular(channel, name);
        if (channel.length != img.height || channel[0].length != img.width) {
            throw new IllegalArgumentException("The " + name + " array is " + describeSize(channel.length, channel[0].length) +
                    ", but the image is " + describeSize(img.height, img.width) + ".  To change the image's size, " +
                    "use setColorChannels(red, green, blue) to set all of the channels at once.");
        }
    }

    // --------------------------------------------------------------------------------------------------------------

    private static final int OPAQUE_ALPHA_VAL = 255;
    private static final int TRANSPARENT_ALPHA_VAL = 0;

    // --- Tracking of color values outside 0-255 --------------------------------------------------------------
    // Out-of-range values are deliberately NOT clamped (students should see and fix the mistake).  Instead the
    // first one is recorded here and DisplayWindow reports it to the student.
    private static String firstOutOfRangeValue = null;
    private static int outOfRangeCount = 0;

    private static void checkRange(int value, String channelName, String location) {
        if (value < 0 || value > 255) {
            if (outOfRangeCount == 0) {
                firstOutOfRangeValue = "a " + channelName + " value of " + value + " " + location;
            }
            outOfRangeCount++;
        }
    }

    /***
     * Describe any color values outside 0-255 that were written since the last call, and reset the tracking.
     * @return a description such as "a red value of 300 at (row 4, col 7) (and 25 other out-of-range values)",
     * or null if there were none.
     */
    static String takeOutOfRangeReport() {
        if (outOfRangeCount == 0) return null;

        String report = firstOutOfRangeValue;
        if (outOfRangeCount > 1) {
            report += " (and " + (outOfRangeCount - 1) + " other out-of-range values)";
        }
        firstOutOfRangeValue = null;
        outOfRangeCount = 0;
        return report;
    }

    protected static ColorComponents2d getColorComponents2d(int[][] rgbPixels) {
        int h = rgbPixels.length;
        int w = rgbPixels[0].length;
        // TODO: arg check not size 0

        ColorComponents2d out = new ColorComponents2d(w, h);
        int spot = 0;    // index into pix

        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                int num = rgbPixels[r][c];
                out.blue[r][c] = (short) (num & 255);
                num = num >> 8;
                out.green[r][c] = (short) (num & 255);
                num = num >> 8;
                out.red[r][c] = (short) (num & 255);
                num = num >> 8;
                out.alpha[r][c] = (short) (num & 255);
            } // for c
        } // for r

        return out;
    }

    private static ColorComponents1d getColorComponents1d(int[][] rgbPixels) {
        int h = rgbPixels.length;
        int w = rgbPixels[0].length;
        // TODO: arg check not size 0

        ColorComponents1d out = new ColorComponents1d(w, h);
        int length = h*w;
        int spot = 0;    // index into pix

        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                int num = rgbPixels[r][c];
                out.blue[spot] = (short) (num & 255);
                num = num >> 8;
                out.green[spot] = (short) (num & 255);
                num = num >> 8;
                out.red[spot] = (short) (num & 255);
                num = num >> 8;
                out.alpha[spot] = (short) (num & 255);
                spot++;
            } // for c
        } // for r

        return out;
    }

    private static ColorComponents2d getColorComponents2d(int[] rgbPixels, int w, int h) {
        ColorComponents2d out = new ColorComponents2d(w, h);
        int spot = 0;    // index into pix

        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                int num = rgbPixels[spot++];
                out.blue[r][c] = (short) (num & 255);
                num = num >> 8;
                out.green[r][c] = (short) (num & 255);
                num = num >> 8;
                out.red[r][c] = (short) (num & 255);
                num = num >> 8;
                out.alpha[r][c] = (short) (num & 255);
            } // for c
        } // for r

        return out;
    }

    private static ColorComponents1d getColorComponents1d(int[] rgbPixels, int w, int h) {
        ColorComponents1d out = new ColorComponents1d(h, w);
        int length = w*h;
        for (int i=0; i < length; i++) {
            int num = rgbPixels[i];
            out.blue[i] = (short) (num & 255);
            num = num >> 8;
            out.green[i] = (short) (num & 255);
            num = num >> 8;
            out.red[i] = (short) (num & 255);
            num = num >> 8;
            out.alpha[i] = (short) (num & 255);
        }

        return out;
    }

    /** Combine four same-size channel arrays into a 1d array of colors (row by row). */
    private static int[] combineColorComponents(short[][] red, short[][] green, short[][] blue, short[][] alpha) {
        int pixheight = red.length;
        int pixwidth = red[0].length;
        int[] pixels = new int[pixwidth * pixheight];

        int spot = 0;
        for (int r = 0; r < pixheight; r++) {
            for (int c = 0; c < pixwidth; c++) {
                if ((red[r][c] | green[r][c] | blue[r][c] | alpha[r][c]) >>> 8 != 0) {   // some value is outside 0-255
                    String location = "at (row " + r + ", col " + c + ")";
                    checkRange(red[r][c], "red", location);
                    checkRange(green[r][c], "green", location);
                    checkRange(blue[r][c], "blue", location);
                    checkRange(alpha[r][c], "alpha", location);
                }
                pixels[spot++] = color(red[r][c], green[r][c], blue[r][c], alpha[r][c]);
            }
        }

        return pixels;
    }

    private static int[] combineColorComponents(short[] red, short[] green, short[] blue, short[] alpha) {
        // TODO: arg checking
        int[] pixels = new int[red.length];

        int tmp;
        int spot = 0;
        for (int i = 0; i < pixels.length; i++) {
            pixels[spot++] = color(red[i], green[i], blue[i], alpha[i]);
        }

        return pixels;
    }

    private static int[] combineColorComponents(short[] red, short[] green, short[] blue) {
        // TODO: arg checking
        int[] pixels = new int[red.length];

        int tmp;
        int spot = 0;
        for (int i = 0; i < pixels.length; i++) {
            pixels[spot++] = color(red[i], green[i], blue[i], OPAQUE_ALPHA_VAL);
        }

        return pixels;
    }

    private static int[] convertToRGBGreyscale(int[] pixels) {
        int[] out = new int[pixels.length];

        for (int i = 0; i < out.length; i++) {
            out[i] = getGreyValue(pixels[i]);
        }

        return out;
    }

    private static short[] convertToShortGreyscale(int[] pixels) {
        short[] out = new short[pixels.length];

        for (int i = 0; i < out.length; i++) {
            out[i] = getGreyShortVal(pixels[i]);
        }

        return out;
    }

    private static short getGreyShortVal(int color) {
        int num = color;
        int blue = num & 255;
        num = num >> 8;
        int green = num & 255;
        num = num >> 8;
        int red = num & 255;
        num = num >> 8;
        int alpha = num & 255;
        int black = (red + green + blue) / 3;
        return (short)black;
    }

    private static int getOpaqueGreyValue(int color) {
        int num = color;
        int blue = num & 255;
        num = num >> 8;
        int green = num & 255;
        num = num >> 8;
        int red = num & 255;
        num = num >> 8;
        int alpha = num & 255;
        int black = (red + green + blue) / 3;
        num = OPAQUE_ALPHA_VAL;
        num = (num << 8) + black;
        num = (num << 8) + black;
        num = (num << 8) + black;
        return num;
    }

    private static int getGreyValue(int color) {
        int num = color;
        int blue = num & 255;
        num = num >> 8;
        int green = num & 255;
        num = num >> 8;
        int red = num & 255;
        num = num >> 8;
        int alpha = num & 255;
        int black = (red + green + blue) / 3;
        num = alpha;
        num = (num << 8) + black;
        num = (num << 8) + black;
        num = (num << 8) + black;
        return num;
    }

    private static int color(int red, int green, int blue) {
        return color(red, green, blue, OPAQUE_ALPHA_VAL);
    }

    private static int color(int red, int green, int blue, int alpha) {
        int tmp = alpha;
        tmp = tmp << 8;
        tmp += red;
        tmp = tmp << 8;
        tmp += green;
        tmp = tmp << 8;
        tmp += blue;
        return tmp;
    }

    private static int getRed(int color) {
        return (color >> 16) & 255;
    }

    private static int getGreen(int color) {
        return (color >> 8) & 255;
    }

    private static int getBlue(int color) {
        return (color & 255);
    }

    private static int getAlpha(int color) {
        return (color >> 24) & 255;
    }

    private static int[][] convertTo2dArray(int[] pixels, int w, int h) {
        int[][] out = new int[h][w];
        int loc = 0;
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                out[r][c] = pixels[loc];
                loc++;
            }
        }

        return out;
    }

    private static short[][] convertTo2dArray(short[] pixels, int w, int h) {
        short[][] out = new short[h][w];
        int loc = 0;
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                out[r][c] = pixels[loc];
                loc++;
            }
        }

        return out;
    }

    private static void fill1dArray(int[][] vals, int[] arr) {
        if (arr.length != vals.length*vals[0].length) {
            System.err.println("in fill1dArray: different number of elements in 2d and 1d arrays");
        }

        int loc = 0;
        for (int r = 0; r < vals.length; r++) {
            for (int c = 0; c < vals[r].length; c++) {
                arr[loc++] = vals[r][c];
            }
        }

        // no return necessary because we just changed the values in arr
    }

    private static void fill1dArray(short[][] vals, int[] arr) {
        if (arr.length != vals.length*vals[0].length) {
            System.err.println("in fill1dArray: different number of elements in 2d and 1d arrays");
        }

        int loc = 0;
        for (int r = 0; r < vals.length; r++) {
            for (int c = 0; c < vals[r].length; c++) {
                if (vals[r][c] < 0 || vals[r][c] > 255) {
                    checkRange(vals[r][c], "grayscale", "at (row " + r + ", col " + c + ")");
                }
                arr[loc++] = shortToRGBGrey(vals[r][c]);
            }
        }

        // no return necessary because we just changed the values in arr
    }

    private static void fill1dArray(short[] vals, int[] arr) {
        for (int i = 0; i < vals.length; i++) {
            if (vals[i] < 0 || vals[i] > 255) {
                checkRange(vals[i], "grayscale", "at index " + i);
            }
            arr[i] = shortToRGBGrey(vals[i]);
        }
    }

    private static int shortToRGBGrey(short val) {
        int num = OPAQUE_ALPHA_VAL;
        num = (num << 8) + val;
        num = (num << 8) + val;
        num = (num << 8) + val;
        return num;
    }

    public PImage getPImage() {
        return img;
    }

    public ColorComponents2d getColorChannels() {
        return DImage.getColorComponents2d(this.getColorPixelGrid());
    }

    public short[][] copy(short[][] arr) {
        if (arr == null) {
            return null;
        }

        int height = arr.length;
        int width = (height > 0) ? arr[0].length : 0;
        short[][] copy = new short[height][width];

        for (int i = 0; i < height; i++) {
            System.arraycopy(arr[i], 0, copy[i], 0, width);
        }

        return copy;
    }

    public short[][] getRedChannel() {
        if (channels == null) {
            this.channels = getColorChannels();
        }

        return copy(this.channels.red);
    }

    public short[][] getBlueChannel() {
        if (channels == null) {
            this.channels = getColorChannels();
        }

        return copy(this.channels.blue);
    }

    public short[][] getGreenChannel() {
        if (channels == null) {
            this.channels = getColorChannels();
        }

        return copy(this.channels.green);
    }

    public short[][] getAlphaChannel() {
        if (channels == null) {
            this.channels = getColorChannels();
        }

        return copy(this.channels.alpha);
    }

    /***
     * Replace the red channel.  It must be the same size as the image (to change the image's size,
     * use setColorChannels to set all of the channels at once).
     */
    public void setRedChannel(short[][] red) {
        checkSingleChannel(red, "red");
        ColorComponents2d current = cachedChannels();
        setChannels(red, current.green, current.blue, current.alpha);
    }

    /***
     * Replace the green channel.  It must be the same size as the image (to change the image's size,
     * use setColorChannels to set all of the channels at once).
     */
    public void setGreenChannel(short[][] green) {
        checkSingleChannel(green, "green");
        ColorComponents2d current = cachedChannels();
        setChannels(current.red, green, current.blue, current.alpha);
    }

    /***
     * Replace the blue channel.  It must be the same size as the image (to change the image's size,
     * use setColorChannels to set all of the channels at once).
     */
    public void setBlueChannel(short[][] blue) {
        checkSingleChannel(blue, "blue");
        ColorComponents2d current = cachedChannels();
        setChannels(current.red, current.green, blue, current.alpha);
    }

    /***
     * Replace the alpha (transparency) channel: 0 is fully transparent, 255 is fully opaque.  It must be the
     * same size as the image.
     */
    public void setAlphaChannel(short[][] alpha) {
        checkSingleChannel(alpha, "alpha");
        ColorComponents2d current = cachedChannels();
        setChannels(current.red, current.green, current.blue, alpha);
    }

    /***
     * Replace the red, green and blue channels (all three arrays must be the same size).  If they are a different
     * size from the image, the image changes to their size, and becomes fully opaque.  Otherwise the image keeps
     * its current alpha (transparency) channel.
     */
    public void setColorChannels(short[][] red, short[][] green, short[][] blue) {
        checkRectangular(red, "red");
        checkSameSize(red, "red", green, "green");
        checkSameSize(red, "red", blue, "blue");

        short[][] alpha;
        if (red.length == img.height && red[0].length == img.width) {
            alpha = cachedChannels().alpha;
        } else {
            alpha = new short[red.length][red[0].length];
            for (short[] row : alpha) Arrays.fill(row, (short) OPAQUE_ALPHA_VAL);
        }
        setChannels(red, green, blue, alpha);
    }

    /***
     * Replace all four channels (all four arrays must be the same size).  If they are a different size from
     * the image, the image changes to their size.
     */
    public void setColorChannels(short[][] red, short[][] green, short[][] blue, short[][] alpha) {
        checkRectangular(red, "red");
        checkSameSize(red, "red", green, "green");
        checkSameSize(red, "red", blue, "blue");
        checkSameSize(red, "red", alpha, "alpha");
        setChannels(red, green, blue, alpha);
    }

    /** Set the image from four channels that have already been checked to be valid and the same size. */
    private void setChannels(short[][] red, short[][] green, short[][] blue, short[][] alpha) {
        int[] pixels = combineColorComponents(red, green, blue, alpha);
        resizeTo(red[0].length, red.length);
        setPixels(pixels);      // also clears the cached channels
    }

    private ColorComponents2d cachedChannels() {
        if (channels == null) {
            this.channels = getColorChannels();
        }
        return channels;
    }

    private static void checkSameSize(short[][] first, String firstName, short[][] other, String otherName) {
        checkRectangular(other, otherName);
        if (other.length != first.length || other[0].length != first[0].length) {
            throw new IllegalArgumentException("All of the color channels must be the same size, but the " + firstName +
                    " array is " + describeSize(first.length, first[0].length) + " and the " + otherName + " array is " +
                    describeSize(other.length, other[0].length) + ".");
        }
    }

    public int getHeight() {
        if (this.img == null) {
            System.err.println("No image defined for core.DImage");
            return 0;
        }

        return img.height;
    }

    public int getWidth() {
        if (this.img == null) {
            System.err.println("No image defined for core.DImage");
            return 0;
        }

        return img.width;
    }

    public void setColorChannels(ColorComponents2d channels) {
        setColorChannels(channels.red, channels.green, channels.blue, channels.alpha);
    }

    // Data transfer object
    private static class ColorComponents2d {
        public int width, height;
        public short[][] red, green, blue, alpha;

        public ColorComponents2d(int width, int height) {
            this.width = width;
            this.height = height;
            red = new short[height][width];
            green = new short[height][width];
            blue = new short[height][width];
            alpha = new short[height][width];
        }
    }

    // Data transfer object
    private static class ColorComponents1d {
        public short[] red, green, blue, alpha;
        public int width, height;

        public ColorComponents1d(int width, int height) {
            this.width = width;
            this.height = height;
            int length = width*height;
            red = new short[length];
            green = new short[length];
            blue = new short[length];
            alpha = new short[length];
        }
    }
}
