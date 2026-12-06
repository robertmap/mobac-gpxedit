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

import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;

import java.io.IOException;

public interface HttpMapSource extends MapSource {
	/**
	 * @return The supported tile update mechanism
	 * @see TileUpdate
	 */
	TileUpdate getTileUpdate();

	String getTileUrl(int zoom, int tilex, int tiley);

	ClassicRequestBuilder getTileRequest(int zoom, int tilex, int tiley) throws IOException;

	void prepareRequest(ClassicRequestBuilder requestBuilder);

	CloseableHttpResponse executeRequest(ClassicHttpRequest request) throws IOException;

	/**
	 * Specifies the different mechanisms for detecting updated tiles respectively
	 * only download newer tiles than those stored locally.
	 *
	 * <ul>
	 * <li>{@link #IfNoneMatch} Server provides ETag header entry for all tiles and
	 * <b>supports</b> conditional download via <code>If-None-Match</code> header
	 * entry.</li>
	 * <li>{@link #ETag} Server provides ETag header entry for all tiles but <b>does
	 * not support</b> conditional download via <code>If-None-Match</code> header
	 * entry.</li>
	 * <li>{@link #IfModifiedSince} Server provides Last-Modified header entry for
	 * all tiles and <b>supports</b> conditional download via
	 * <code>If-Modified-Since</code> header entry.</li>
	 * <li>{@link #LastModified} Server provides Last-Modified header entry for all
	 * tiles but <b>does not support</b> conditional download via
	 * <code>If-Modified-Since</code> header entry.</li>
	 * <li>{@link #None} The server does not support any of the listed
	 * mechanisms.</li>
	 * </ul>
	 */
	enum TileUpdate {
		IfNoneMatch, ETag, IfModifiedSince, LastModified, None
	}
}
