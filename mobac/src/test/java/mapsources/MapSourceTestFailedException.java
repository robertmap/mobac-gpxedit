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

import mobac.program.interfaces.MapSource;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.Header;

import java.io.StringWriter;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public class MapSourceTestFailedException extends Exception {

	private static final long serialVersionUID = 1L;

	final int httpResponseCode;
	final List<Header> responseHeaders;
	final URI url;
	final Class<? extends MapSource> mapSourceClass;

	public MapSourceTestFailedException(MapSource mapSource, String msg, URI url, CloseableHttpResponse response) {
		super(msg);
		this.mapSourceClass = mapSource.getClass();
		this.url = url;
		this.httpResponseCode = response.getCode();
		this.responseHeaders = new ArrayList<>(List.of(response.getHeaders()));
	}

	public MapSourceTestFailedException(MapSource mapSource, URI url, CloseableHttpResponse response) {
		this(mapSource, "", url, response);
	}

	public MapSourceTestFailedException(Class<? extends MapSource> mapSourceClass, URI url, int httpResponseCode) {
		super();
		this.mapSourceClass = mapSourceClass;
		this.url = url;
		this.httpResponseCode = httpResponseCode;
		this.responseHeaders = List.of();
	}

	public int getHttpResponseCode() {
		return httpResponseCode;
	}

	@Override
	public String getMessage() {
		String msg = super.getMessage();
		msg = "MapSource test failed: " + msg + " " + mapSourceClass.getSimpleName() + " HTTP " + httpResponseCode
				+ "\n" + url;
		if (!responseHeaders.isEmpty()) {
			msg += "\n" + printHeaders(responseHeaders);
		}
		return msg;
	}

	protected String printHeaders(List<Header> headers) {
		StringWriter sw = new StringWriter();
		sw.append("Headers:\n");
		for (Header header : headers) {
			sw.append(header.getName()).append(" = ").append(header.getValue()).append("\n");
		}
		return sw.toString();
	}

}
