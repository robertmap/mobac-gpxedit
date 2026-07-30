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
package mapsources;

import junit.framework.TestCase;
import mobac.mapsources.AbstractHttpMapSource;
import mobac.program.interfaces.HttpMapSource;
import mobac.program.interfaces.MapSource.LoadMethod;
import mobac.program.interfaces.MapSpace;
import mobac.program.model.EastNorthCoordinate;
import mobac.tools.Cities;
import mobac.utilities.imageio.ImageFormatDetector;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;

@SuppressWarnings("JUnitMalformedDeclaration")
public class MapSourceTestCase extends TestCase {

	private final HttpMapSource mapSource;
	private final EastNorthCoordinate testCoordinate;

	public MapSourceTestCase(HttpMapSource mapSource) {
		this(mapSource, Cities.getTestCoordinate(mapSource, Cities.BERLIN));
	}

	public MapSourceTestCase(HttpMapSource mapSource, EastNorthCoordinate testCoordinate) {
		super(mapSource.getName());
		this.mapSource = mapSource;
		this.testCoordinate = testCoordinate;
	}

	public void runMapSourceTest() throws Exception {
		runTest();
	}

	@Override
	protected void runTest() throws Exception {
		int zoom = mapSource.getMaxZoom();

		MapSpace mapSpace = mapSource.getMapSpace();
		int tilex = mapSpace.cLonToX(testCoordinate.lon, zoom) / mapSpace.getTileSize();
		int tiley = mapSpace.cLatToY(testCoordinate.lat, zoom) / mapSpace.getTileSize();

		if (mapSource instanceof AbstractHttpMapSource) {
			try {
				mapSource.getTileData(-1, 0, 0, LoadMethod.SOURCE);
			} catch (Exception e) {
			}
		}

		ClassicRequestBuilder requestBuilder = mapSource.getTileRequest(zoom, tilex, tiley);
		if (requestBuilder == null) {
			throw new RuntimeException("No tile request for coordinates");
		}
		mapSource.prepareRequest(requestBuilder);
		ClassicHttpRequest request = requestBuilder.build();
		try (CloseableHttpResponse response = mapSource.executeRequest(request)) {
			// if (c.getResponseCode() == 302) {
			// log.debug(c.getResponseMessage());
			// }
			if (response.getCode() != 200) {
				throw new MapSourceTestFailedException(mapSource, request.getUri(), response);
			}
			byte[] imageData = response.getEntity().getContent().readAllBytes();
			if (imageData.length == 0) {
				throw new MapSourceTestFailedException(mapSource, "Image data empty", request.getUri(), response);
			}
			if (ImageFormatDetector.getImageType(imageData) == null) {
				throw new MapSourceTestFailedException(mapSource, "Image data of unknown format", request.getUri(),
						response);
			}
			switch (mapSource.getTileUpdate()) {
				case ETag :
				case IfNoneMatch :
					if (response.getFirstHeader("ETag") == null) {
						throw new MapSourceTestFailedException(mapSource,
								"No ETag present but map sources uses " + mapSource.getTileUpdate() + "\n",
								request.getUri(), response);
					}
					break;
				case LastModified :
					if (response.getFirstHeader("Last-Modified") == null) {
						throw new MapSourceTestFailedException(mapSource,
								"No Last-Modified entry present but map sources uses " + mapSource.getTileUpdate()
										+ "\n",
								request.getUri(), response);
					}
					break;
				default :
			}
		}
	}
}
