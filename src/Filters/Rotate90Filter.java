package Filters;

import Interfaces.PixelFilter;
import core.DImage;

/***
 * An example of a filter that changes the shape of the image: it rotates the image 90 degrees
 * clockwise, so a wide image becomes a tall one.
 *
 * To make a filter that changes the size of the image, make new arrays of the size you want,
 * fill them in, and pass them to img.setColorChannels(...) (or img.setPixels(...) for greyscale).
 */
public class Rotate90Filter implements PixelFilter {

    @Override
    public DImage processImage(DImage img) {
        short[][] red = rotateClockwise(img.getRedChannel());
        short[][] green = rotateClockwise(img.getGreenChannel());
        short[][] blue = rotateClockwise(img.getBlueChannel());

        // the image changes to the size of the new arrays
        img.setColorChannels(red, green, blue);
        return img;
    }

    /***
     * Return a new 2d array with the values of grid rotated 90 degrees clockwise.
     * The rows of grid become the columns of the result.
     */
    private short[][] rotateClockwise(short[][] grid) {
        int numRows = grid.length;
        int numCols = grid[0].length;

        // the rotated array has as many rows as grid has columns, and vice versa
        short[][] rotated = new short[numCols][numRows];

        for (int r = 0; r < numRows; r++) {
            for (int c = 0; c < numCols; c++) {
                // the top row of grid becomes the right-most column of rotated
                rotated[c][numRows - 1 - r] = grid[r][c];
            }
        }

        return rotated;
    }
}
