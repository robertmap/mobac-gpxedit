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

import mobac.program.tiledatawriter.TileImageJpegDataWriter;
import mobac.program.tiledatawriter.TileImageJpegDataWriterBuilder;
import mobac.tools.testtileserver.TestTileServer.TestTileServerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Serial;

/**
 * Generates for each request a png tile of size 256x256 containing the url
 * request broken down to multiple lines.
 *
 * @author r_x
 */
public class JpgTileGeneratorServlet extends AbstractTileGeneratorServlet {

	private static final Logger LOG = LoggerFactory.getLogger(JpgTileGeneratorServlet.class);

	@Serial
	private static final long serialVersionUID = -4050944407020892987L;
	private final TileImageJpegDataWriter jpgWriter;

	/**
	 * @param compressionLevel
	 *            [0..100]
	 */
	public JpgTileGeneratorServlet(TestTileServerConfig config, int compressionLevel) {
		super(config);
		jpgWriter = new TileImageJpegDataWriterBuilder(compressionLevel / 100d).build();
	}

	@Override
	protected void generateTile(HttpServletRequest request, HttpServletResponse response) throws IOException {
		BufferedImage tile = generateImage(request, false);
		response.setContentType("image/jpeg");
		try (ByteArrayOutputStream bout = new ByteArrayOutputStream(32000)) {
			synchronized (jpgWriter) {
				jpgWriter.processImage(tile, bout);
			}
			byte[] buf = bout.toByteArray();
			response.setContentLength(buf.length);
			response.getOutputStream().write(buf);
		}
	}
}
