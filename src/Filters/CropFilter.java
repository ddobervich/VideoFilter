package Filters;

import Interfaces.PixelFilter;
import core.DImage;

/***
 * An example of a filter that changes the size of the image: it keeps only the middle of the
 * image, cutting off a quarter of the width and height from each side.
 *
 * To make a filter that changes the size of the image, make new arrays of the size you want,
 * fill them in, and pass them to img.setColorChannels(...) (or img.setPixels(...) for greyscale).
 */
public class CropFilter implements PixelFilter {

    @Override
    public DImage processImage(DImage img) {
        short[][] red = img.getRedChannel();
        short[][] green = img.getGreenChannel();
        short[][] blue = img.getBlueChannel();

        // the new image is half as tall and half as wide as the original
        int newHeight = img.getHeight() / 2;
        int newWidth = img.getWidth() / 2;

        // where the part we keep starts in the original image
        int startRow = img.getHeight() / 4;
        int startCol = img.getWidth() / 4;

        short[][] newRed = new short[newHeight][newWidth];
        short[][] newGreen = new short[newHeight][newWidth];
        short[][] newBlue = new short[newHeight][newWidth];

        for (int r = 0; r < newHeight; r++) {
            for (int c = 0; c < newWidth; c++) {
                newRed[r][c] = red[startRow + r][startCol + c];
                newGreen[r][c] = green[startRow + r][startCol + c];
                newBlue[r][c] = blue[startRow + r][startCol + c];
            }
        }

        // the image changes to the size of the new arrays
        img.setColorChannels(newRed, newGreen, newBlue);
        return img;
    }
}
