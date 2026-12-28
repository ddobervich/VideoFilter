package Interfaces;

import core.DImage;

public interface Interactive {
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
     * The keys f, s, p and b (and F, S, P, B) are used by the display window, so they are NOT passed to
     * this method.
     *
     * @param key the character of the key that was pressed, e.g. 'a', 'A' or '+'
     */
    public void keyPressed(char key);
}
