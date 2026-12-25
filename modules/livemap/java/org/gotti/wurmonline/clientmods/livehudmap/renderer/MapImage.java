package org.gotti.wurmonline.clientmods.livehudmap.renderer;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/** The image a map renderer draws into, and the pixel helpers the surface and cave renderers share. */
final class MapImage {

	private BufferedImage image;

	/**
	 * The image the map is drawn into, kept between renders while the size stays the same.
	 * LiveMap copies it into the texture data straight away, so it is free again before the next render.
	 */
	BufferedImage reuse(int width, int height) {
		if (image == null || image.getWidth() != width || image.getHeight() != height) {
			image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		}
		return image;
	}

	/** The packed RGB pixels of a TYPE_INT_RGB image, row by row. */
	static int[] pixels(BufferedImage image) {
		return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
	}

	/** Packs one pixel the way WritableRaster.setPixels stores the r, g, b samples. */
	static int rgb(int r, int g, int b) {
		return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
	}
}
