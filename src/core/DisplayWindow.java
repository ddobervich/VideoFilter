package core;

import Interfaces.Drawable;
import Interfaces.Interactive;
import Interfaces.PixelFilter;
import com.github.eduramiba.webcamcapture.drivers.NativeDriver;
import com.github.sarxos.webcam.Webcam;
import processing.core.PApplet;
import processing.core.PImage;
// VIDEO (unsupported for now): video files used Processing's video library.  The video code is commented out
// below (search for "VIDEO (unsupported") so it can be put back.  To restore it, add a version of the video
// library that works with this version of Processing, then uncomment that code.
// import processing.video.Movie;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;

/**
 * Display class for working with image filters
 * by David Dobervich
 */
public class DisplayWindow extends PApplet {
    private static final int WEBCAM = 1;
    private static final int IMAGE = 2;
    private static final int VIDEO = 3;     // VIDEO (unsupported for now): never used until video support is restored

    private Webcam webcam;
    // private Movie movie;     // VIDEO (unsupported for now)
    private DImage inputImage;

    private boolean currentlyViewingFilteredImage = false;
    private int source;
    private DImage frame, filteredFrame, oldFilteredFrame, currentDisplayFrame;
    private boolean loading = false;

    private int centerX, centerY;

    private PixelFilter filter;
    private int count = 0;
    private String colorString = "";
    private boolean paused = false;
    private boolean needsRefilter = false;  // run the filter on the current frame again, even if paused
    private boolean reportedMissingFilter = false;
    private String filterErrorMessage = null;   // non-null after the filter throws an exception; the filter is stopped until cleared
    private String outOfRangeWarning = null;    // non-null while the filter is writing color values outside 0-255
    private boolean outOfRangeWarningPrinted = false;   // the console explanation is printed once per filter
    private String reportedTooLargeSize = null;     // the last too-large image size explained on the console

    private static final int STATUS_BAR_HEIGHT = 40;    // the bar of text at the bottom of the window

    private int initWidth = 900;
    private int initHeight = 800;

    private static String DEFAULT_FILTER = "DoNothingFilter";

    public void settings() {
        initializeImageSource(args);

        try {
            for (String arg : args) {
                int index = arg.indexOf("dimensions:");
                if (index != -1) {
                    String dimString = arg.substring(index + "dimensions:".length());
                    initWidth = Integer.parseInt(dimString.substring(0, dimString.indexOf("x")));
                    initHeight = Integer.parseInt(dimString.substring(dimString.indexOf("x") + 1));
                }
            }
        } catch (Exception e) {
            System.err.println("Error setting dimensions. Using defaults of 900x800");
        }

        size(initWidth, initHeight);
        centerX = width / 2;
        centerY = (height - STATUS_BAR_HEIGHT) / 2;     // center images in the space above the status bar
    }

    private void initializeImageSource(String[] args) {
        if (args == null || args.length == 0) {         // if no input provided, do it interactively with user
            if (!chooseSourceInteractively(true)) quitBecauseNoSource();
            return;
        }

        String sourcePath = null;
        for (String arg : args) {
            int startIndex = arg.indexOf("filepath:");
            if (startIndex != -1) {
                sourcePath = arg.substring(startIndex + "filepath:".length());
            }
        }
        if (sourcePath == null) {
            System.err.println("malformed image source path.  Format \"filepath:<the file path>\"");
            if (!chooseSourceInteractively(true)) quitBecauseNoSource();
            return;
        }
        this.inputImage = tryToLoadStillImage(sourcePath);
        source = IMAGE;

        if (inputImage == null) {
            // VIDEO (unsupported for now): anything that wasn't an image used to be opened as a video:
            // this.movie = new Movie(this, sourcePath);
            // this.source = VIDEO;
            System.err.println(cannotLoadMessage(sourcePath) + "  Check the file path you gave DisplayWindow (e.g. in RunMe).");
            System.err.println("The program is closing.");
            System.exit(0);
        }
    }

    private static final String[] VIDEO_EXTENSIONS = {".mp4", ".mov", ".avi", ".mkv", ".webm", ".m4v", ".mpg", ".mpeg"};

    /** Explain why a file couldn't be loaded as an image (pointing out that video files aren't supported). */
    private static String cannotLoadMessage(String path) {
        String lowerCasePath = path.toLowerCase();
        for (String extension : VIDEO_EXTENSIONS) {
            if (lowerCasePath.endsWith(extension)) {
                return path + " is a video file.  Video files aren't supported right now: please use a still image " +
                        "(such as a .png or .jpg file) or the webcam.";
            }
        }
        if (!new File(path).exists()) {
            return "Could not find the file " + path + ".";
        }
        return "Could not load " + path + " as an image.  Please use a .png, .jpg or .gif file.";
    }

    private void quitBecauseNoSource() {
        System.err.println("No image source was chosen, so the program is closing.");
        System.exit(0);
    }

    /***
     * Ask the user whether to use an image file or the webcam.
     * @param atStartup true when the program is starting: if the webcam can't be used, the user is asked to
     *                  pick an image instead.  Otherwise (switching with 'b') the current source is kept.
     * @return true if a source was chosen; false if the user closed the dialog or cancelled (nothing changes).
     */
    private boolean chooseSourceInteractively(boolean atStartup) {
        final int IMAGE_BUTTON = 0;     // showOptionDialog returns the index of the button clicked, or -1 if closed
        final int WEBCAM_BUTTON = 1;
        Object[] options = {"Load image from disk",
                "Use a webcam"};
        int choice = JOptionPane.showOptionDialog(null,
                "What source would you like to use?",
                "Source",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[WEBCAM_BUTTON]);

        if (choice == WEBCAM_BUTTON) {
            String problem = openWebcam();
            if (problem == null) {
                this.source = WEBCAM;
                return true;
            }

            System.err.println(problem);
            if (!atStartup) {
                System.err.println("Keeping the current image source.");
                return false;
            }
            JOptionPane.showMessageDialog(null, problem + "\n\nPlease choose an image file to use instead.",
                    "Webcam not available", JOptionPane.WARNING_MESSAGE);
            return chooseImageFile();
        }
        if (choice == IMAGE_BUTTON) {
            return chooseImageFile();
        }
        return false;       // the dialog was closed
    }

    /***
     * Open the default webcam at its largest size, if it isn't open already.
     * @return null if the webcam is ready, otherwise an explanation of the problem.
     */
    private String openWebcam() {
        if (webcam != null && webcam.isOpen()) return null;

        System.out.println("Loading webcam...");
        try {
            useMacWebcamDriverIfNeeded();
            webcam = Webcam.getDefault();
            if (webcam == null) {
                return "No webcam was found.  Check that one is connected (and that this program is allowed to use it).";
            }

            // use the largest size the webcam supports (drivers don't all list the sizes in order)
            Dimension largest = null;
            for (Dimension size : webcam.getViewSizes()) {
                if (largest == null || size.width * size.height > largest.width * largest.height) {
                    largest = size;
                }
            }
            if (largest != null) {
                webcam.setViewSize(largest);
            }
            if (!webcam.open()) {
                webcam = null;
                return "The webcam could not be opened.  Another program may be using it.";
            }
            return null;
        } catch (Exception | LinkageError e) {
            webcam = null;
            // A LinkageError (possibly wrapped in other exceptions) means the webcam library's native code
            // couldn't be loaded on this computer, rather than a problem with the camera itself.
            for (Throwable cause = e; cause != null; cause = cause.getCause()) {
                if (cause instanceof LinkageError) {
                    e.printStackTrace();
                    return "The webcam library could not be loaded on this computer (" +
                            cause.getClass().getSimpleName() + ").  The details are printed on the console.";
                }
            }
            return "The webcam could not be opened (" + e.getMessage() + ").  Another program may be using it.";
        }
    }

    private static boolean macWebcamDriverSet = false;

    /***
     * webcam-capture's built-in driver uses QTKit on macOS, which Apple removed in macOS 10.15, and it has no
     * Apple Silicon version, so on a Mac we use a driver based on AVFoundation instead (from the
     * webcam-capture-driver-native library).  Windows and Linux keep the built-in driver.
     * This has to happen before the first call to Webcam.getDefault().
     */
    private static void useMacWebcamDriverIfNeeded() {
        boolean isMac = System.getProperty("os.name", "").toLowerCase().startsWith("mac");
        if (isMac && !macWebcamDriverSet) {
            Webcam.setDriver(new NativeDriver());
            macWebcamDriverSet = true;
        }
    }

    /***
     * Let the user pick an image file and load it.
     * @return true if a file was chosen; false if the user cancelled (nothing changes).
     */
    private boolean chooseImageFile() {
        while (true) {
            String sourcePath = fileChooser();
            if (sourcePath == null) return false;

            DImage loaded = tryToLoadStillImage(sourcePath);
            if (loaded != null) {
                this.inputImage = loaded;
                this.source = IMAGE;
                return true;
            }

            // VIDEO (unsupported for now): anything that wasn't an image used to be opened as a video:
            // this.movie = new Movie(this, sourcePath);
            // this.source = VIDEO;
            // return true;
            String problem = cannotLoadMessage(sourcePath);
            System.err.println(problem);
            JOptionPane.showMessageDialog(null, problem + "\n\nPlease choose another file.",
                    "Can't use that file", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** @return the path of the file the user chose, or null if they cancelled. */
    private String fileChooser() {
        String userDirLocation = System.getProperty("user.dir");
        File userDir = new File(userDirLocation + "/images");

        JFileChooser fc = new JFileChooser(userDir);
        int returnVal = fc.showOpenDialog(null);
        if (returnVal != JFileChooser.APPROVE_OPTION || fc.getSelectedFile() == null) return null;
        return fc.getSelectedFile().getAbsolutePath();
    }

    /** @return the image at path, or null if it couldn't be loaded as an image. */
    private DImage tryToLoadStillImage(String path) {
        try {
            PImage input = this.loadImage(path);
            if (input == null || input.width <= 0 || input.height <= 0) {
                return null;    // Processing's loadImage returns null (or an empty image) when it can't load the file
            }
            return new DImage(input);
        } catch (Exception e) {
            return null;
        }
    }

    public void setup() {
        // (the source was chosen, and the webcam opened if needed, in settings())
        // VIDEO (unsupported for now):
        // if (source == VIDEO && movie != null) {
        //     movie.play();
        // }

        System.out.println("Keys:  f = choose a filter   s = switch between original and filtered image   " +
                "p = pause / unpause   b = choose a different image source (image file or webcam)");
        System.out.println("All other keys are passed to your filter's keyPressed method, if it is Interactive.");

        // A still image doesn't change, so don't re-filter it every frame: stay paused and re-filter only when
        // something changes (needsRefilter).  Pressing 'p' re-filters every frame, for filters that animate.
        paused = (source == IMAGE);
        needsRefilter = true;

        // Load the filter here rather than in settings(): a Drawable filter's setup(window) may call
        // Processing functions (loadImage, textFont, createGraphics...) that aren't allowed in settings().
        this.filter = loadNewFilter(DEFAULT_FILTER);
    }

    public void draw() {
        background(200);
        if (!paused || (needsRefilter && frame == null)) {
            fetchImageAndApplyFilter();
        } else if (needsRefilter) {
            applyFilterToImage(frame.getPImage());      // re-filter the frame being shown, without fetching a new one
        }
        needsRefilter = false;
        if (frame == null) return;

        if (oldFilteredFrame == null) oldFilteredFrame = frame;

        DImage currentFiltered = (!loading && filteredFrame != null) ? filteredFrame : oldFilteredFrame;
        currentDisplayFrame = (!currentlyViewingFilteredImage) ? frame : currentFiltered;

        if (!currentlyViewingFilteredImage) {
            drawFrame(frame, frame, currentFiltered, centerX - frame.getWidth() / 2, centerY - frame.getHeight() / 2);
        } else {        // viewing filtered
            drawFrame(currentFiltered, frame, currentFiltered, centerX - currentFiltered.getWidth() / 2, centerY - currentFiltered.getHeight() / 2);
        }

        fill(200);
        rect(0, height - STATUS_BAR_HEIGHT, width, STATUS_BAR_HEIGHT);
        fill(0);

        count++;
        if (count == 11) {
            colorString = colorStringAt(mouseX, mouseY);
            count = 0;
        }
        fill(0);
        textSize(16);
        float textY = height - STATUS_BAR_HEIGHT / 2f - 2;

        // mouse position and color on the left
        String readout = mousePositionString(currentDisplayFrame) + " " + colorString;
        textAlign(LEFT, CENTER);
        text(readout, 10, textY);
        float readoutEnd = 10 + textWidth(readout) + 20;

        // hints on the right, laid out right to left so they don't overlap each other or move around
        String pauseHint;
        if (filterErrorMessage != null) {
            pauseHint = "Press 'p' to retry";
        } else if (paused) {
            pauseHint = "Press 'p' to unpause";
        } else {
            pauseHint = "Press 'p' to pause";
        }
        String filterHint = null;
        if (filter == null) {
            filterHint = "Press 'f' to load a filter";
        } else if (!currentlyViewingFilteredImage) {
            filterHint = "Press 's' to show filtered image";
        }

        // (in a narrow window, a hint that would overlap the readout is left out)
        textAlign(RIGHT, CENTER);
        float rightEdge = width - 10;
        if (rightEdge - textWidth(pauseHint) >= readoutEnd) {
            text(pauseHint, rightEdge, textY);
            rightEdge -= textWidth(pauseHint) + 30;
            if (filterHint != null && rightEdge - textWidth(filterHint) >= readoutEnd) {
                text(filterHint, rightEdge, textY);
            }
        }

        float messageY = 0;
        if (filterErrorMessage != null) {
            messageY = drawMessageBox(filterErrorMessage + "\nThe filter has been stopped.  Press 'p' to try running it again, " +
                    "or 'f' to choose a filter.  See the console for the full error.", messageY, color(180, 0, 0));
        }
        if (outOfRangeWarning != null) {
            messageY = drawMessageBox("Warning: your filter set " + outOfRangeWarning + ".  Color values must be between 0 and 255, " +
                    "so you may see strange colors.  See the console for details.", messageY, color(150, 80, 0));
        }
        String tooLarge = imageTooLargeMessage(currentDisplayFrame);
        if (tooLarge != null) {
            drawMessageBox(tooLarge, messageY, color(150, 80, 0));
        }

        stroke(200);
        strokeWeight(1);
        line(0, mouseY, width, mouseY);
        line(mouseX, 0, mouseX, height);
    }

    /***
     * Images are never scaled to fit the window, so if the image on screen is bigger than the space available,
     * explain that only part of it is visible (on the console once per size, and on screen while it lasts).
     * @return the message to show on screen, or null if the image fits.
     */
    private String imageTooLargeMessage(DImage shown) {
        int roomWidth = width;
        int roomHeight = height - STATUS_BAR_HEIGHT;
        if (shown.getWidth() <= roomWidth && shown.getHeight() <= roomHeight) {
            return null;
        }

        String which = currentlyViewingFilteredImage ? "filtered" : "original";
        String message = "The " + which + " image is " + shown.getWidth() + "x" + shown.getHeight() +
                ", but the window only has room for " + roomWidth + "x" + roomHeight +
                ", so you're only seeing the middle of it.  Use a smaller image, or a bigger window: " +
                "DisplayWindow.showFor(path, width, height) in RunMe.";

        String sizeDescription = which + " " + shown.getWidth() + "x" + shown.getHeight();
        if (!sizeDescription.equals(reportedTooLargeSize)) {    // print once per size, not every frame
            reportedTooLargeSize = sizeDescription;
            System.err.println("Note: " + message);
        }
        return message;
    }

    private void fetchImageAndApplyFilter() {
        if (source == IMAGE) {
            applyFilterToImage(inputImage.getPImage());
        }
        if (source == WEBCAM) {
            if (webcam == null) return;
            BufferedImage img = webcam.getImage();
            if (img == null) return;
            applyFilterToImage(toPImage(img));
        }
    }

    /**
     * Copy a webcam image into a PImage.  This uses getRGB, which reads the colors correctly whatever the image's
     * pixel layout is.  (Processing's PImageAWT doesn't: the macOS webcam driver gives TYPE_INT_BGR images, which
     * PImageAWT reads as if they were RGB, so red and blue come out swapped.)
     */
    private PImage toPImage(BufferedImage img) {
        PImage result = createImage(img.getWidth(), img.getHeight(), RGB);
        img.getRGB(0, 0, img.getWidth(), img.getHeight(), result.pixels, 0, img.getWidth());
        result.updatePixels();
        return result;
    }

    private String colorStringAt(int mouseX, int mouseY) {
        loadPixels();
        int c = pixels[mouseY * width + mouseX];
        float red = red(c);
        float green = green(c);
        float blue = blue(c);
        return "r: " + red + " g: " + green + " b: " + blue;
    }

    private int getImageMouseX(DImage displayImage) {
        return mouseX - centerX + displayImage.getWidth() / 2;
    }

    private int getImageMouseY(DImage displayImage) {
        return mouseY - centerY + displayImage.getHeight() / 2;
    }

    private String mousePositionString(DImage displayImage) {
        return "(" + getImageMouseX(displayImage) + ", " + getImageMouseY(displayImage) + ")";
    }

    /***
     * Draw a message in a white box across the top of the window, wrapping long lines.
     * @return the y coordinate just below the box (so several messages can be stacked)
     */
    private float drawMessageBox(String message, float y, int textColor) {
        float margin = 8;
        float textWidthAvailable = width - 2 * margin;
        textSize(14);
        float lineHeight = textAscent() + textDescent() + 2;

        int lines = 0;
        for (String line : message.split("\n")) {
            lines += Math.max(1, (int) Math.ceil(textWidth(line) * 1.1 / textWidthAvailable));   // estimate wrapped lines
        }
        float boxHeight = lines * lineHeight + 2 * margin;

        noStroke();
        fill(255, 230);
        rect(0, y, width, boxHeight);
        fill(textColor);
        textAlign(LEFT, TOP);
        text(message, margin, y + margin, textWidthAvailable, boxHeight - margin);
        return y + boxHeight;
    }

    public void drawFrame(DImage toDisplay, DImage original, DImage filtered, int x, int y) {
        image(toDisplay.getPImage(), x, y);

        if (filter instanceof Drawable && filterErrorMessage == null) {
            pushMatrix();
            translate(x, y);
            try {
                ((Drawable) filter).drawOverlay(this, original, filtered);
                checkForOutOfRangeValues(false);
            } catch (Exception | StackOverflowError e) {
                reportFilterCrash("drawOverlay", e);
            } finally {
                popMatrix();
            }
        }
    }

    /***
     * Called when the student's filter throws an exception.  Prints the full stack trace to the console
     * and stops running the filter (filterErrorMessage is also shown in the window) until the user
     * presses 'p' to retry or 'f' to choose a filter.
     */
    private void reportFilterCrash(String methodName, Throwable e) {
        String filterName = filter.getClass().getSimpleName();
        String exceptionDescription = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());

        System.err.println();
        System.err.println("*** Your filter " + filterName + " threw an exception in its " + methodName + " method. ***");
        System.err.println("The filter has been stopped.  Press 'p' to try running it again, or 'f' to choose a filter.");
        System.err.println("(Changes you make to your code take effect the next time you run the program.)");
        System.err.println("Look for the first line below that mentions your filter's file to find where the problem is:");
        e.printStackTrace();

        filterErrorMessage = "Error: " + filterName + "." + methodName + "(...) threw " + exceptionDescription;
    }

    /***
     * Called after running the student's code.  If it wrote color values outside 0-255 (which DImage does NOT
     * clamp), explain the problem on the console (once per filter) and remember it for the on-screen warning.
     * @param clearIfNone true after processImage: if this run was fine, remove the on-screen warning.
     */
    private void checkForOutOfRangeValues(boolean clearIfNone) {
        String problem = DImage.takeOutOfRangeReport();
        if (problem == null) {
            if (clearIfNone) outOfRangeWarning = null;
            return;
        }

        outOfRangeWarning = problem;
        if (!outOfRangeWarningPrinted) {
            outOfRangeWarningPrinted = true;
            System.err.println();
            System.err.println("*** WARNING: Your filter " + filter.getClass().getSimpleName() + " set " + problem + ". ***");
            System.err.println("Color values must be between 0 and 255.  Values outside that range are NOT fixed for you:");
            System.err.println("each color is stored in 8 bits, so the extra bits spill into the neighboring color channel");
            System.err.println("(and the transparency), giving strange colors or even invisible pixels.  For example, a red");
            System.err.println("value of 300 is stored as red 44 and makes the pixel fully transparent.");
            System.err.println("Check your math, and make sure your values stay between 0 and 255.");
            System.err.println("(This message is printed once per filter.  The window shows a warning while it keeps happening.)");
        }
    }

    public void applyFilterToImage(PImage img) {
        oldFilteredFrame = filteredFrame;
        loading = true;

        frame = new DImage(img);
        filteredFrame = new DImage(frame);
        filteredFrame = runFilters(filteredFrame);

        loading = false;
    }

    // VIDEO (unsupported for now): Processing's video library calls this when a new video frame is ready.
    // (Note: it runs on a different thread from draw(), so frame/filteredFrame would need synchronizing.)
    // public void movieEvent(Movie m) {
    //     if (paused) return;
    //
    //     oldFilteredFrame = filteredFrame;
    //     loading = true;
    //     m.read();
    //     frame = new DImage(m.get());
    //     filteredFrame = new DImage(frame);
    //     filteredFrame = runFilters(filteredFrame);
    //
    //     loading = false;
    // }

    private DImage runFilters(DImage frameToFilter) {
        if (filter == null) {
            if (!reportedMissingFilter) {   // only say this once; draw() runs ~60 times per second
                System.err.println("Error: No filter is loaded, so the image is shown unfiltered.  Press 'f' to load one.");
                reportedMissingFilter = true;
            }
            return filteredFrame;
        } else if (filterErrorMessage != null) {
            return frameToFilter;   // the filter crashed earlier and is stopped: show the unfiltered image
        } else {
            DImage output;
            try {
                output = filter.processImage(frameToFilter);
            } catch (Exception | StackOverflowError e) {
                reportFilterCrash("processImage", e);
                return frameToFilter;
            }
            checkForOutOfRangeValues(true);
            if (output == null) {
                String filterName = filter.getClass().getSimpleName();
                System.err.println();
                System.err.println("*** Your filter " + filterName + "'s processImage method returned null. ***");
                System.err.println("It needs to return the filtered image: usually that means ending it with \"return img;\".");
                System.err.println("The filter has been stopped.  Press 'p' to try running it again, or 'f' to choose a filter.");
                System.err.println("(Changes you make to your code take effect the next time you run the program.)");
                filterErrorMessage = "Error: " + filterName + ".processImage(...) returned null instead of an image.  " +
                        "(Usually it should end with \"return img;\".)";
                return frameToFilter;
            }
            return output;
        }
    }

    public void keyReleased() {
        if (key == 'f' || key == 'F') {
            PixelFilter selected = selectNewFilterDialog();
            if (selected != this.filter) {      // a new filter was loaded (not cancelled, not a failed load)
                this.filter = selected;
                filterErrorMessage = null;
                outOfRangeWarning = null;
                outOfRangeWarningPrinted = false;
            }
            needsRefilter = true;   // apply the new filter to the current frame (stays paused if paused)
        }

        if (key == 's' || key == 'S') {
            currentlyViewingFilteredImage = !currentlyViewingFilteredImage;
        }

        if (key == 'b' || key == 'B') {
            // Movie previousMovie = movie;       // VIDEO (unsupported for now)
            if (chooseSourceInteractively(false)) {      // if they cancel, keep the current source
                // stop the previous source if it isn't being used any more
                // VIDEO (unsupported for now):
                // if (previousMovie != null && (source != VIDEO || movie != previousMovie)) {
                //     previousMovie.stop();
                //     if (movie == previousMovie) movie = null;
                // }
                if (source != WEBCAM && webcam != null && webcam.isOpen()) {
                    webcam.close();
                }
                // VIDEO (unsupported for now):
                // if (source == VIDEO && movie != null) {
                //     movie.play();
                // }

                frame = null;                   // show the new source (fetched on the next draw)
                needsRefilter = true;
                paused = (source == IMAGE);
            }
        }

        if (key == 'p' || key == 'P') {
            if (filterErrorMessage != null) {   // the filter crashed earlier: 'p' means "try running it again"
                filterErrorMessage = null;
                needsRefilter = true;
            } else {
                paused = !paused;
            }

            // VIDEO (unsupported for now):
            // if (source != WEBCAM && movie != null) {
            //     if (paused) {
            //         movie.pause();
            //     } else {
            //         movie.play();
            //     }
            // }
        }
    }

    /** The keys the display window uses itself (in either case); they are not passed to filters. */
    private static final String FRAMEWORK_KEYS = "fspb";

    private static boolean isFrameworkKey(char k) {
        return FRAMEWORK_KEYS.indexOf(Character.toLowerCase(k)) != -1;
    }

    /***
     * Pass key presses to an Interactive filter as soon as the key goes down (so holding a key down
     * repeats it).  The framework's own keys are handled in keyReleased instead.
     */
    public void keyPressed() {
        if (isFrameworkKey(key)) return;    // f, s, p and b are used by the display window, not passed to filters

        if (frame != null && (filter instanceof Interactive) && filterErrorMessage == null) {
            try {
                ((Interactive) filter).keyPressed(key, keyCode);
                checkForOutOfRangeValues(false);
                needsRefilter = true;   // the key may have changed the filter's settings
            } catch (Exception | StackOverflowError e) {
                reportFilterCrash("keyPressed", e);
            }
        }
    }

    public void mouseReleased() {
        if (this.filter instanceof Interactive && filterErrorMessage == null) {
            if (frame != null && filteredFrame != null) {
                // Coordinates are relative to the image on screen (original or filtered), which matters when
                // the filter changes the image's size.  This matches the overlay and the status bar.
                DImage shown = (currentDisplayFrame != null) ? currentDisplayFrame : frame;
                String shownName = currentlyViewingFilteredImage ? "filtered" : "original";
                int imageX = getImageMouseX(shown);
                int imageY = getImageMouseY(shown);
                if (imageX < 0 || imageX >= shown.getWidth() || imageY < 0 || imageY >= shown.getHeight()) {
                    System.err.println("You clicked at (" + imageX + ", " + imageY + "), which is outside the " +
                            shown.getWidth() + "x" + shown.getHeight() + " " + shownName + " image (x must be 0 to " +
                            (shown.getWidth() - 1) + ", y must be 0 to " + (shown.getHeight() - 1) +
                            "), so your mouseClicked method was not called.");
                    return;
                }
                try {
                    ((Interactive) filter).mouseClicked(imageX, imageY, frame, filteredFrame);
                    checkForOutOfRangeValues(false);
                    needsRefilter = true;   // the click may have changed the filter's settings
                } catch (Exception | StackOverflowError e) {
                    reportFilterCrash("mouseClicked", e);
                }
            } else {
                if (frame == null) System.err.println("Original frame is null!");
                if (filteredFrame == null) System.err.println("Filtered frame is null!");
            }
        }
    }

    /***
     * Create an instance of the filter class Filters.<name>.  If anything goes wrong, explain what
     * happened on the console and return null.
     */
    private PixelFilter loadNewFilter(String name) {
        String fullName = "Filters." + name;

        Class<?> c;
        try {
            c = Class.forName(fullName);
        } catch (ClassNotFoundException e) {
            System.err.println("Could not find a class named " + fullName + ".  Double-check the spelling " +
                    "(capitalization matters) and that the file starts with \"package Filters;\".");
            return null;
        } catch (ExceptionInInitializerError e) {
            System.err.println("Setting up the static variables of " + name + " threw an exception:");
            e.getCause().printStackTrace();
            return null;
        }

        if (!PixelFilter.class.isAssignableFrom(c)) {
            System.err.println(name + " does not implement PixelFilter, so it can't be used as a filter.  " +
                    "(Its class header should look like: public class " + name + " implements PixelFilter)");
            return null;
        }

        PixelFilter f;
        try {
            f = (PixelFilter) c.getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException e) {
            System.err.println(name + " needs a constructor that takes no inputs, like: public " + name + "() { ... }");
            return null;
        } catch (InstantiationException e) {
            System.err.println(name + " is abstract (or an interface), so it can't be created.  Load a class that extends it instead.");
            return null;
        } catch (IllegalAccessException e) {
            System.err.println("The constructor for " + name + " needs to be public: public " + name + "() { ... }");
            return null;
        } catch (InvocationTargetException e) {
            System.err.println("The constructor for " + name + " threw an exception:");
            e.getCause().printStackTrace();
            return null;
        }

        if (f instanceof Drawable) {
            System.out.println(name + " is a Drawable filter.  Running its setup(...) method.");
            try {
                ((Drawable) f).setup(this);
            } catch (Exception | StackOverflowError e) {
                System.err.println("The setup(...) method of " + name + " threw an exception:");
                e.printStackTrace();
                return null;
            }
        }

        return f;
    }

    private PixelFilter selectNewFilterDialog() {
        String userDirLocation = System.getProperty("user.dir");
        File filterDir = new File(userDirLocation, "src/Filters");

        String[] files = filterDir.list();
        if (files == null) {
            System.err.println("Could not find the folder " + filterDir.getAbsolutePath() + " to list your filters.  " +
                    "The program needs to be run from the project's main folder (the one that contains src), " +
                    "but it is running from " + userDirLocation + ".");
            return this.filter;
        }

        // one entry per .java file (skipping folders and other files), in alphabetical order
        ArrayList<String> filters = new ArrayList<>();
        for (String file : files) {
            if (file.endsWith(".java") && new File(filterDir, file).isFile()) {
                filters.add(file.substring(0, file.length() - ".java".length()));
            }
        }
        if (filters.isEmpty()) {
            System.err.println("There are no .java files in " + filterDir.getAbsolutePath() + ", so there are no filters to choose from.");
            return this.filter;
        }
        filters.sort(String.CASE_INSENSITIVE_ORDER);

        String initialChoice = (this.filter != null) ? this.filter.getClass().getSimpleName() : DEFAULT_FILTER;
        Object name = JOptionPane.showInputDialog(null, "Select your filter", "Filter Selection", JOptionPane.QUESTION_MESSAGE,
                null, filters.toArray(), initialChoice);
        if (name == null) return this.filter;       // if they hit 'cancel' return the current filter.

        PixelFilter newFilter = loadNewFilter(name.toString());
        if (newFilter == null) {
            String current = (this.filter == null) ? "No filter is loaded." :
                    "Still using " + this.filter.getClass().getSimpleName() + ".";
            System.err.println("Could not load " + name + " (see the error above). " + current);
            return this.filter;
        }
        return newFilter;
    }

    public static void showFor(String filePath) {
        PApplet.main("core.DisplayWindow", new String[]{"filepath:" + filePath});
    }

    public static void showFor(String filePath, int width, int height) {
        PApplet.main("core.DisplayWindow", new String[]{"filepath:" + filePath, "dimensions:" + width + "x" + height});
    }

    public static void showFor(String filePath, int width, int height, String default_filter) {
        DEFAULT_FILTER = default_filter;
        PApplet.main("core.DisplayWindow", new String[]{"filepath:" + filePath, "dimensions:" + width + "x" + height});
    }

    public static void getInputInteractively() {
        PApplet.main("core.DisplayWindow", new String[]{});
    }

    public static void getInputInteractively(int width, int height) {
        PApplet.main("core.DisplayWindow", new String[]{"dimensions:" + width + "x" + height});
    }
}

