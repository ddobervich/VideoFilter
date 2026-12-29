package Interfaces;

import core.DImage;
import processing.core.PConstants;

public interface Interactive {

    // --- Constants for keyPressed ------------------------------------------------------------------------
    // These are the same values Processing uses, so you can use them just like in a Processing sketch.
    // Any class that implements Interactive can use them by name, e.g.  if (key == CODED && keyCode == UP)

    /** The value of key when a special key with no character (an arrow key, shift, ...) was pressed. */
    int CODED = PConstants.CODED;

    /** Values of keyCode for special keys (check them only when key == CODED). */
    int UP = PConstants.UP;
    int DOWN = PConstants.DOWN;
    int LEFT = PConstants.LEFT;
    int RIGHT = PConstants.RIGHT;
    int SHIFT = PConstants.SHIFT;
    int CONTROL = PConstants.CONTROL;
    int ALT = PConstants.ALT;

    /** Values of key for keys that are characters but hard to type in quotes.  (The Esc key closes the window.) */
    char BACKSPACE = PConstants.BACKSPACE;
    char TAB = PConstants.TAB;
    char ENTER = PConstants.ENTER;
    char RETURN = PConstants.RETURN;
    char DELETE = PConstants.DELETE;

    /***
     * Action you wish to perform when the mouse is clicked or key is pressed.
     * For example, on mouseClicked you could store the color of the pixel where
     * the mouse was clicked to set a threshold or a target color.
     *
     * The coordinates are measured from the upper left corner of the image currently on screen: the original
     * image, or the filtered image if you pressed 's' to show it.  (This only matters if your filter changes the
     * image's size.)  Clicks outside that image are not passed to this method.
     *
     * @param mouseX the x coordinate where the mouse was clicked ( with (0, 0) the upper left corner of the image on screen )
     * @param mouseY the y coordinate where the mouse was clicked ( with (0, 0) the upper left corner of the image on screen )
     * @param original the original unfiltered image.
     * @param filtered the output from running processImage on the original image.
     */
    public void mouseClicked(int mouseX, int mouseY, DImage original, DImage filtered);

    /***
     * Action you wish to perform when a key is pressed.  This runs as soon as the key goes down, and
     * runs again and again while the key is held down.  After it runs, the image is filtered again so
     * you can see the effect of any change.
     *
     * This works the same way as Processing: for a normal key, key is its character.  For a special key
     * that has no character (like the arrow keys), key is CODED and keyCode says which key it was:
     *
     *     if (key == CODED) {
     *         if (keyCode == UP) threshold += 5;
     *         if (keyCode == DOWN) threshold -= 5;
     *     } else if (key == '+') {
     *         ...
     *     }
     *
     * (keyCode is also set for normal keys, but use key for those: keyCode is the same for 'a' and 'A'.)
     *
     * The keys f, s, p and b (and F, S, P, B) are used by the display window, so they are NOT passed to
     * this method.
     *
     * @param key the character of the key that was pressed, e.g. 'a', 'A' or '+', or CODED for a special key
     * @param keyCode which special key was pressed (UP, DOWN, LEFT, RIGHT, SHIFT, CONTROL or ALT) when key is CODED
     */
    public void keyPressed(char key, int keyCode);
}
