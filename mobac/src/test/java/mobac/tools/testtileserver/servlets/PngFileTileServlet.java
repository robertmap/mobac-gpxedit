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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Returns for each an every request the same static png file. For performance
 * reasons the file "tile.png" is cached on servlet initialization.
 *
 * @author r_x
 */
public class PngFileTileServlet extends AbstractTileServlet {

	private static final Logger LOG = LoggerFactory.getLogger(PngFileTileServlet.class);

	public static final String[] IMAGE_NAMES = {"tile.png", "gradient.png", "cross.png"};
	private final int imageNum;
	private byte[] fileContent = null;

	public PngFileTileServlet(TestTileServerConfig config, int imageNum) {
		super(config);
		this.imageNum = imageNum;
	}

	@Override
	public void init() throws ServletException {
		super.init();
		String image = IMAGE_NAMES[imageNum];
		String path = "images/" + image;
		try (InputStream in = this.getClass().getResourceAsStream(path)) {
			if (in == null) {
				throw new RuntimeException("Resource image not found: " + path);
			}
			fileContent = in.readAllBytes();
			LOG.info("Static png file {} loaded successfully", image);
		} catch (IOException e) {
			LOG.error("Error loading static png file {}", image, e);
		}
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		response.setContentType("image/png");
		response.setContentLength(fileContent.length);
		OutputStream out = response.getOutputStream();
		out.write(fileContent);
		out.close();
		response.flushBuffer();
	}

}
