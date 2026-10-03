/*******************************************************************************
 * Copyright (c) MOBAC developers
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 ******************************************************************************/
package mobac.mapsources.impl;

import mobac.exceptions.UnrecoverableDownloadException;
import mobac.gui.mapview.PreviewMap;
import mobac.mapsources.mapspace.MercatorPower2MapSpace;
import mobac.program.interfaces.DebugMapSource;
import mobac.program.interfaces.MapSource;
import mobac.program.interfaces.MapSpace;
import mobac.program.model.MapSourceLoaderInfo;
import mobac.program.model.TileImageType;
import mobac.utilities.imageio.Png4BitWriter;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.zip.Deflater;

public class Debug256MapSource implements MapSource, DebugMapSource {

	private static final byte[] COLORS = {0, //
			(byte) 0xff, (byte) 0xff, (byte) 0xff, // white
			(byte) 0xcc, (byte) 0xcc, (byte) 0xcc, // light gray
			(byte) 0xff, (byte) 0x00, (byte) 0x00 // red
	};
	private static final IndexColorModel COLOR_MODEL = new IndexColorModel(8, 3, COLORS, 1, false);
	private static final Font FONT_LARGE = new Font("Sans Serif", Font.BOLD, 30);
	private static final Font FONT_SMALL = new Font("Sans Serif", Font.BOLD, 15);
	private static final int PNG_COMPRESSION_LEVEL = Deflater.NO_COMPRESSION;
	private static final Color COLOR_WHITE = new Color(COLORS[1] & 0xFF, COLORS[2] & 0xFF, COLORS[3] & 0xFF);
	private static final Color COLOR_GREY = new Color(COLORS[4] & 0xFF, COLORS[5] & 0xFF, COLORS[6] & 0xFF);
	private static final Color COLOR_RED = new Color(COLORS[7] & 0xFF, COLORS[8] & 0xFF, COLORS[9] & 0xFF);

	public Debug256MapSource() {
	}

	public Color getBackgroundColor() {
		return Color.BLACK;
	}

	public MapSpace getMapSpace() {
		return MercatorPower2MapSpace.INSTANCE_256;
	}

	public int getMaxZoom() {
		return PreviewMap.MAX_ZOOM;
	}

	public int getMinZoom() {
		return 0;
	}

	public String getName() {
		return "Debug";
	}

	public byte[] getTileData(int zoom, int x, int y, LoadMethod loadMethod)
			throws IOException, UnrecoverableDownloadException, InterruptedException {
		ByteArrayOutputStream buf = new ByteArrayOutputStream(16000);
		// ImageIO.write(getTileImage(zoom, x, y, LoadMethod.DEFAULT), "png", buf);
		String pngMetaText = String.format("zoom=%d x=%d y=%d", zoom, x, y);
		Png4BitWriter.writeImage(buf, getTileImage(zoom, x, y, loadMethod), PNG_COMPRESSION_LEVEL, pngMetaText);
		return buf.toByteArray();
	}

	public BufferedImage getTileImage(int zoom, int x, int y, LoadMethod loadMethod) {
		int tileSize = getMapSpace().getTileSize();
		BufferedImage image = new BufferedImage(tileSize, tileSize, BufferedImage.TYPE_BYTE_INDEXED, COLOR_MODEL);
		Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(COLOR_WHITE);
			g2.fillRect(0, 0, tileSize - 1, tileSize - 1);
			g2.setColor(COLOR_GREY);
			g2.drawRect(0, 0, tileSize - 1, tileSize - 1);
			g2.drawRect(1, 1, tileSize - 3, tileSize - 3);
			g2.drawLine(0, 0, tileSize - 1, tileSize - 1);
			g2.drawLine(tileSize - 1, 0, 0, tileSize - 1);
			g2.setFont(FONT_LARGE);
			g2.drawString("x: " + x, 8, 40);
			g2.drawString("y: " + y, 8, 75);
			g2.drawString("z: " + zoom, 8, 110);
			// Draw point and the center coordinates
			int center = tileSize / 2;
			int tileCX = x * tileSize + center;
			int tileCY = y * tileSize + center;
			double lon = getMapSpace().cXToLon(tileCX, zoom);
			double lat = getMapSpace().cYToLat(tileCY, zoom);
			String coordStr = String.format(Locale.US, "lat/lon: %.4f/%.4f", lat, lon);
			g2.setColor(COLOR_GREY);
			g2.setFont(FONT_SMALL);
			java.awt.FontMetrics fm = g2.getFontMetrics();
			int textX = center - fm.stringWidth(coordStr) / 2;
			int textY = center + 18;
			g2.drawString(coordStr, textX, textY);
			g2.setColor(COLOR_RED);
			g2.fillOval(center - 2, center - 2, 4, 4);
			return image;
		} finally {
			g2.dispose();
		}
	}

	public TileImageType getTileImageType() {
		return TileImageType.PNG;
	}

	public MapSourceLoaderInfo getLoaderInfo() {
		return null;
	}

	public void setLoaderInfo(MapSourceLoaderInfo loaderInfo) {
		throw new RuntimeException("LoaderInfo can not be set");
	}

	@Override
	public String getDisplayName() {
		return "Debug 256x256";
	}

	@Override
	public String toString() {
		return getDisplayName();
	}
}
