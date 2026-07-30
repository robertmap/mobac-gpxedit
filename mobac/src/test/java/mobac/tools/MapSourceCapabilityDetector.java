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
package mobac.tools;

import jakarta.xml.bind.JAXBException;
import mobac.mapsources.DefaultMapSourcesManager;
import mobac.mapsources.MapSourcesManager;
import mobac.program.Logging;
import mobac.program.ProgramInfo;
import mobac.program.interfaces.HttpMapSource;
import mobac.program.interfaces.MapSource;
import mobac.program.interfaces.MapSpace;
import mobac.program.model.EastNorthCoordinate;
import mobac.program.model.Settings;
import mobac.program.model.TileImageType;
import mobac.utilities.imageio.ImageFormatDetector;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import static mobac.tools.Cities.BERLIN;

public class MapSourceCapabilityDetector {

	public static final Logger log = LoggerFactory.getLogger(MapSourceCapabilityDetector.class);

	public static final SecureRandom RND = new SecureRandom();

	public static final EastNorthCoordinate C_DEFAULT = BERLIN;
	static final byte[] HEX_CHAR_TABLE = {(byte) '0', (byte) '1', (byte) '2', (byte) '3', (byte) '4', (byte) '5',
			(byte) '6', (byte) '7', (byte) '8', (byte) '9', (byte) 'a', (byte) 'b', (byte) 'c', (byte) 'd', (byte) 'e',
			(byte) 'f'};
	private final HttpMapSource mapSource;
	private final EastNorthCoordinate coordinate;
	private final int zoom;
	private String url;
	private Header[] headers = new Header[0];
	private boolean eTagPresent = false;
	private boolean expirationTimePresent = false;
	private boolean lastModifiedTimePresent = false;
	private boolean ifNoneMatchSupported = false;
	private boolean ifModifiedSinceSupported = false;
	private String contentType = "?";

	public MapSourceCapabilityDetector(Class<? extends HttpMapSource> mapSourceClass, EastNorthCoordinate coordinate,
			int zoom) throws InstantiationException, IllegalAccessException, IllegalArgumentException,
			InvocationTargetException, NoSuchMethodException, SecurityException {
		this(mapSourceClass.getConstructor().newInstance(), coordinate, zoom);
	}

	public MapSourceCapabilityDetector(HttpMapSource mapSource, EastNorthCoordinate coordinate, int zoom) {
		this.mapSource = mapSource;
		if (mapSource == null) {
			throw new NullPointerException("MapSource not set");
		}
		this.coordinate = coordinate;
		this.zoom = zoom;
	}

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		Logging.configureLogging();
		ProgramInfo.initialize();
		try {
			Settings.load();
		} catch (JAXBException e) {
			System.err.println(e.getMessage());
		}
		DefaultMapSourcesManager.initialize();
		MapSourcesManager.getInstance().getAllMapSources();
		List<MapSourceCapabilityDetector> result = testMapSource("NzTopoMaps", new EastNorthCoordinate());
		MapSourceCapabilityGUI gui = new MapSourceCapabilityGUI(result);
		gui.setVisible(true);
	}

	public static List<MapSourceCapabilityDetector> testMapSource(Class<? extends HttpMapSource> mapSourceClass) {
		return testMapSource(mapSourceClass, Cities.getTestCoordinate(mapSourceClass, C_DEFAULT));
	}

	public static List<MapSourceCapabilityDetector> testMapSource(Class<? extends HttpMapSource> mapSourceClass,
			EastNorthCoordinate coordinate) {
		if (coordinate == null) {
			throw new NullPointerException("Coordinate not set for " + mapSourceClass.getSimpleName());
		}
		try {
			return testMapSource(mapSourceClass.getConstructor().newInstance(), coordinate);
		} catch (Exception e) {
			System.err.println("Error while testing map source: " + e.getMessage());
			return null;
		}
	}

	public static List<MapSourceCapabilityDetector> testMapSource(String mapSourceName,
			EastNorthCoordinate coordinate) {
		MapSource mapSource = MapSourcesManager.getInstance().getSourceByName(mapSourceName);
		if (!(mapSource instanceof HttpMapSource)) {
			throw new RuntimeException("Not an HTTP map source: " + mapSource.getName());
		}
		return testMapSource((HttpMapSource) mapSource, coordinate);
	}

	public static List<MapSourceCapabilityDetector> testMapSource(HttpMapSource mapSource,
			EastNorthCoordinate coordinate) {
		if (mapSource == null) {
			throw new RuntimeException("Not an HTTP map source: " + mapSource.getName());
		}
		ArrayList<MapSourceCapabilityDetector> result = new ArrayList<>();
		for (int zoom = mapSource.getMinZoom(); zoom < mapSource.getMaxZoom(); zoom++) {
			MapSourceCapabilityDetector mstd = new MapSourceCapabilityDetector(mapSource, coordinate, zoom);
			mstd.testMapSource();
			result.add(mstd);
			// log.trace(mstd);
		}
		return result;
	}

	private static String b2s(boolean b) {
		if (b) {
			return "supported";
		} else {
			return "-";
		}
	}

	public static String getHexString(byte[] raw) throws UnsupportedEncodingException {
		byte[] hex = new byte[2 * raw.length];
		int index = 0;

		for (byte b : raw) {
			int v = b & 0xFF;
			hex[index++] = HEX_CHAR_TABLE[v >>> 4];
			hex[index++] = HEX_CHAR_TABLE[v & 0xF];
		}
		return new String(hex, StandardCharsets.US_ASCII);
	}

	public void testMapSource() {
		try {
			log.debug("Testing {}", mapSource);

			MapSpace mapSpace = mapSource.getMapSpace();
			int tilex = mapSpace.cLonToX(coordinate.lon, zoom) / mapSpace.getTileSize();
			int tiley = mapSpace.cLatToY(coordinate.lat, zoom) / mapSpace.getTileSize();

			ClassicRequestBuilder requestBuilder = mapSource.getTileRequest(zoom, tilex, tiley);
			if (requestBuilder == null) {
				return;
			}
			mapSource.prepareRequest(requestBuilder);
			String requestUrl = String.valueOf(requestBuilder.getUri());
			url = requestUrl;
			log.trace("Sample url: {}", requestUrl);
			log.trace("Connecting...");
			try (CloseableHttpResponse response = mapSource.executeRequest(requestBuilder.build())) {
				log.debug("Connection established - response HTTP {}", response.getCode());
				headers = response.getHeaders();
				if (response.getCode() != 200) {
					return;
				}

				byte[] content = response.getEntity() == null ? null : response.getEntity().getContent().readAllBytes();
				TileImageType detectedContentType = ImageFormatDetector.getImageType(content);

				String responseContentType = getHeaderValue(response, "Content-Type");
				contentType = mapContentType(responseContentType);
				if (detectedContentType != null && contentType.equals(detectedContentType.getFileExt())) {
					contentType += " (verified)";
				} else {
					contentType += " (unverified)";
				}
				log.debug("Image format          : {}", contentType);

				String eTag = getHeaderValue(response, "ETag");
				eTagPresent = (eTag != null);
				if (eTagPresent) {
					testIfNoneMatch(content, eTag);
				}

				long exp = parseHttpDateHeader(getHeaderValue(response, "Expires"));
				expirationTimePresent = (getHeaderValue(response, "expires") != null) && (exp != 0);
				long modified = parseHttpDateHeader(getHeaderValue(response, "Last-Modified"));
				lastModifiedTimePresent = (getHeaderValue(response, "last-modified") != null) && (modified != 0);

				testIfModified();
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
		log.debug("\n");
	}

	private void testIfNoneMatch(byte[] content, String eTag) throws Exception {
		MessageDigest md5 = MessageDigest.getInstance("MD5");
		byte[] digest = md5.digest(content);
		String hexDigest = getHexString(digest);
		// log.debug("content MD5 : " + hexDigest);
		if (hexDigest.equals(eTag)) {
			log.debug("eTag content          : md5 hex string");
		}
		String quotedHexDigest = "\"" + hexDigest + "\"";
		if (quotedHexDigest.equals(eTag)) {
			log.debug("eTag content          : quoted md5 hex string");
		}

		ClassicRequestBuilder requestBuilder = ClassicRequestBuilder.get(url);
		mapSource.prepareRequest(requestBuilder);
		requestBuilder.setHeader("If-None-Match", eTag);
		try (CloseableHttpResponse c2 = mapSource.executeRequest(requestBuilder.build())) {
			int code = c2.getCode();
			boolean supported = (code == 304);
			ifNoneMatchSupported = supported;
		}
	}

	private void testIfModified() throws IOException {
		ClassicRequestBuilder requestBuilder = ClassicRequestBuilder.get(url);
		mapSource.prepareRequest(requestBuilder);
		requestBuilder.setHeader("If-Modified-Since", formatHttpDate(System.currentTimeMillis() + 1000));
		try (CloseableHttpResponse c2 = mapSource.executeRequest(requestBuilder.build())) {
			int code = c2.getCode();
			boolean supported = (code == 304);
			ifModifiedSinceSupported = supported;
		}
	}

	protected void printHeaders() {
		log.trace("\nHeaders:");
		for (Header header : headers) {
			log.debug("{} = {}", header.getName(), header.getValue());
		}
	}

	private static String getHeaderValue(CloseableHttpResponse response, String name) {
		Header header = response.getFirstHeader(name);
		if (header == null) {
			return null;
		}
		return header.getValue();
	}

	private static String mapContentType(String contentTypeHeader) {
		if (contentTypeHeader == null) {
			return "unknown: null";
		}
		String contentType = contentTypeHeader.toLowerCase();
		int semicolon = contentType.indexOf(';');
		if (semicolon > 0) {
			contentType = contentType.substring(0, semicolon);
		}
		if (contentType.startsWith("image/")) {
			contentType = contentType.substring(6);
			if ("png".equals(contentType)) {
				return "png";
			}
			if ("jpeg".equals(contentType) || "jpg".equals(contentType)) {
				return "jpg";
			}
		}
		return "unknown: " + contentTypeHeader;
	}

	private static String formatHttpDate(long epochMillis) {
		return DateTimeFormatter.RFC_1123_DATE_TIME
				.format(java.time.Instant.ofEpochMilli(epochMillis).atZone(java.time.ZoneOffset.UTC));
	}

	private static long parseHttpDateHeader(String headerValue) {
		if (headerValue == null || headerValue.isEmpty()) {
			return 0;
		}
		try {
			ZonedDateTime dateTime = ZonedDateTime.parse(headerValue, DateTimeFormatter.RFC_1123_DATE_TIME);
			return dateTime.toInstant().toEpochMilli();
		} catch (DateTimeParseException e) {
			log.debug("Failed to parse HTTP date header {}: {}", headerValue, e.getMessage());
			return 0;
		}
	}

	@Override
	public String toString() {
		StringWriter sw = new StringWriter();
		sw.append("Mapsource.........: " + mapSource.getName() + "\n");
		sw.append("Current TileUpdate: " + mapSource.getTileUpdate() + "\n");
		sw.append("If-None-Match.....: " + b2s(ifNoneMatchSupported) + "\n");
		sw.append("ETag..............: " + b2s(eTagPresent) + "\n");
		sw.append("If-Modified-Since.: " + b2s(ifModifiedSinceSupported) + "\n");
		sw.append("LastModified......: " + b2s(lastModifiedTimePresent) + "\n");
		sw.append("Expires...........: " + b2s(expirationTimePresent) + "\n");

		return sw.toString();
	}

	public int getZoom() {
		return zoom;
	}

	public boolean iseTagPresent() {
		return eTagPresent;
	}

	public boolean isExpirationTimePresent() {
		return expirationTimePresent;
	}

	public boolean isLastModifiedTimePresent() {
		return lastModifiedTimePresent;
	}

	public boolean isIfModifiedSinceSupported() {
		return ifModifiedSinceSupported;
	}

	public boolean isIfNoneMatchSupported() {
		return ifNoneMatchSupported;
	}

	public String getContentType() {
		return contentType;
	}
}
