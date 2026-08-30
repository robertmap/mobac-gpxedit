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
package mobac.program.interfaces;

import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import mobac.exceptions.TileException;
import mobac.exceptions.UnrecoverableDownloadException;
import mobac.gui.mapview.JMapViewer;
import mobac.program.jaxb.MapSourceAdapter;
import mobac.program.model.MapSourceLoaderInfo;
import mobac.program.model.TileImageType;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;

//License: GPL. Copyright 2008 by Jan Peter Stotz

/**
 * @author Jan Peter Stotz
 */
@XmlJavaTypeAdapter(MapSourceAdapter.class)
public interface MapSource {

	/**
	 * Specifies the maximum zoom value. The number of zoom levels is [0..
	 * {@link #getMaxZoom()}].
	 *
	 * @return maximum zoom value that has to be smaller or equal to
	 *         {@link JMapViewer#MAX_ZOOM}
	 */
	int getMaxZoom();

	/**
	 * Specifies the minimum zoom value. This value is usually 0. Only for maps that
	 * cover a certain region up to a limited zoom level this method should return a
	 * value different than 0.
	 *
	 * @return minimum zoom value - usually 0
	 */
	int getMinZoom();

	/**
	 * A tile layer name has to be unique and has to consist only of characters
	 * valid for filenames.
	 *
	 * @return Name of the tile layer
	 */
	String getName();

	/**
	 * @return Display name of the tile layer. This name is used in the GUI and may
	 *         contain any characters.
	 */
	String getDisplayName();

	/**
	 * Used by MapSourcesManager to set the display name of a tile layer, if a
	 * duplicate display name is detected.
	 *
	 * @param displayName
	 *            Display name of the tile layer. This name is used in the GUI and
	 *            may contain any characters.
	 */
	void setDisplayName(String displayName);

	/**
	 * @param zoom
	 * @param x
	 * @param y
	 * @param loadMethod
	 *            TODO
	 * @return
	 * @throws IOException
	 * @throws InterruptedException
	 * @throws UnrecoverableDownloadException
	 */
	byte[] getTileData(int zoom, int x, int y, LoadMethod loadMethod)
			throws IOException, TileException, InterruptedException;

	/**
	 * @param zoom
	 * @param x
	 * @param y
	 * @param loadMethod
	 * @return
	 * @throws IOException
	 * @throws UnrecoverableDownloadException
	 * @throws InterruptedException
	 */
	BufferedImage getTileImage(int zoom, int x, int y, LoadMethod loadMethod)
			throws IOException, TileException, InterruptedException;

	/**
	 * Specifies the tile image type. For tiles rendered by Mapnik or Osmarenderer
	 * this is usually {@link TileImageType#PNG}.
	 *
	 * @return file extension of the tile image type
	 */
	TileImageType getTileImageType();

	MapSpace getMapSpace();

	Color getBackgroundColor();

	@XmlTransient
	MapSourceLoaderInfo getLoaderInfo();

	void setLoaderInfo(MapSourceLoaderInfo loaderInfo);

	enum LoadMethod {
		DEFAULT, CACHE, SOURCE
	}

}
