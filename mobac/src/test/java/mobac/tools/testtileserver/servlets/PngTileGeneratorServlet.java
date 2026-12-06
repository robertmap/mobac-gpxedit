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
package mobac.tools.testtileserver.servlets;

import mobac.tools.testtileserver.TestTileServer.TestTileServerConfig;
import mobac.utilities.imageio.Png4BitWriter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Generates for each request a png tile of size 256x256 containing the url
 * request broken down to multiple lines.
 *
 * Request parameters:
 * <ul>
 * <li><code>transparent</code> (boolean) - default false</li>
 * </ul>
 *
 * @author r_x
 */
public class PngTileGeneratorServlet extends AbstractTileGeneratorServlet {

	private final int deflaterCompressionLevel;

	/**
	 * @param deflaterCompressionLevel
	 *            one of {@link java.util.zip.Deflater} compression levels
	 */
	public PngTileGeneratorServlet(TestTileServerConfig config, int deflaterCompressionLevel) {
		super(config);
		this.deflaterCompressionLevel = deflaterCompressionLevel;
	}

	@Override
	protected void generateTile(HttpServletRequest request, HttpServletResponse response) throws IOException {
		boolean transparent = Boolean.parseBoolean(request.getParameter("transparent"));
		BufferedImage tile = generateImage(request, transparent);
		response.setContentType("image/png");
		ByteArrayOutputStream bout = new ByteArrayOutputStream(16000);
		String url = request.getRequestURL() + request.getQueryString();
		Png4BitWriter.writeImage(bout, tile, deflaterCompressionLevel, transparent, url);
		byte[] buf = bout.toByteArray();
		response.setContentLength(buf.length);
		response.getOutputStream().write(buf);
	}

}
