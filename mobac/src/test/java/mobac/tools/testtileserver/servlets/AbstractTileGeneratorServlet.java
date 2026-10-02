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

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.IOException;

/**
 * Supported HTTP GET parameters:
 *
 * <ul>
 * <li><code>imageType</code> - Specifies the {@link BufferedImage} imageType of
 * the generated image (default TYPE_BYTE_INDEXED). Possible values are:
 * <ul>
 * <li><code>int_rgb</code> TYPE_INT_RGB</li>
 * <li><code>int_argb</code> TYPE_INT_ARGB</li>
 * <li><code>3byte_bgr</code> TYPE_3BYTE_BGR</li>
 * <li><code>4byte_abgr</code> TYPE_4BYTE_ABGR</li>
 * </ul>
 * </li>
 * </ul>
 */
public abstract class AbstractTileGeneratorServlet extends AbstractTileServlet {

	private static final Logger LOG = LoggerFactory.getLogger(AbstractTileGeneratorServlet.class);

	private static final byte[] COLORS_SOLID = {0, //
			(byte) 0xff, (byte) 0xff, (byte) 0xff, // white
			(byte) 0xff, (byte) 0x00, (byte) 0x00 // red
	};

	private static final byte[] COLORS_TRANSPARENT = {0, //
			(byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, // transparent
			(byte) 0xff, (byte) 0x00, (byte) 0x00, (byte) 0xff // red
	};

	private static final IndexColorModel COLOR_MODEL_SOLID = new IndexColorModel(8, 2, COLORS_SOLID, 1, false);
	private static final IndexColorModel COLOR_MODEL_TRANSPARENT = new IndexColorModel(8, 2, COLORS_TRANSPARENT, 1,
			true);

	private static final Font FONT_SMALL = new Font("Sans Serif", Font.BOLD, 12);

	protected AbstractTileGeneratorServlet(TestTileServerConfig config) {
		super(config);
	}

	protected BufferedImage generateImage(HttpServletRequest request, boolean transparent) {
		int imageType = getImageType(request);
		BufferedImage tile;
		if (imageType == BufferedImage.TYPE_BYTE_INDEXED) {
			tile = new BufferedImage(256, 256, imageType, transparent ? COLOR_MODEL_TRANSPARENT : COLOR_MODEL_SOLID);
		} else {
			tile = new BufferedImage(256, 256, imageType);
		}

		Graphics2D g2 = tile.createGraphics();
		try {
			if (transparent) {
				g2.setColor(new Color(0, 0, 0, 0));
			} else {
				g2.setColor(Color.WHITE);
			}
			g2.fillRect(0, 0, 255, 255);
			g2.setColor(Color.RED);
			g2.drawRect(0, 0, 255, 255);
			g2.drawLine(0, 0, 255, 255);
			g2.drawLine(255, 0, 0, 255);
			String url = request.getRequestURL().toString();
			String query = request.getQueryString();
			if (query != null) {
				url += "?" + query;
			}
			LOG.debug(url);
			String[] strings = url.split("[&?]");
			int y = 40;
			g2.setFont(FONT_SMALL);
			for (String s : strings) {
				g2.drawString(s, 8, y);
				g2.setFont(FONT_SMALL);
				y += 20;
			}
		} finally {
			g2.dispose();
		}
		return tile;
	}

	private int getImageType(HttpServletRequest request) {
		String imageType = request.getParameter("imageType");
		int def = BufferedImage.TYPE_BYTE_INDEXED;
		if (imageType == null) {
			return def;
		}
		imageType = imageType.toLowerCase();
		switch (imageType) {
			case "int_rgb" :
				return BufferedImage.TYPE_INT_RGB;
			case "int_argb" :
				return BufferedImage.TYPE_INT_ARGB;
			case "3byte_bgr" :
				return BufferedImage.TYPE_3BYTE_BGR;
			case "4byte_abgr" :
				return BufferedImage.TYPE_4BYTE_ABGR;
			default :
				return def;
		}
	}

	protected abstract void generateTile(HttpServletRequest req, HttpServletResponse response) throws IOException;

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse response) throws IOException {
		try {
			generateTile(req, response);
		} catch (Exception e) {
			LOG.error("Error processing GET request", e);
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.setContentType("text/plain");
			response.getWriter().write("Error processing request: " + e);
		} finally {
			response.flushBuffer();
		}
	}

}
