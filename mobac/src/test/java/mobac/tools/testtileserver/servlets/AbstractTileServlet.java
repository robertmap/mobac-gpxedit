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
import mobac.tools.testtileserver.io.TestTileServerResponseWrapper;
import mobac.utilities.Utilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public abstract class AbstractTileServlet extends HttpServlet {

	private static final Logger LOG = LoggerFactory.getLogger(AbstractTileServlet.class);

	protected static final SecureRandom RND = new SecureRandom();

	private final MessageDigest md5;
	private final TestTileServerConfig config;

	public AbstractTileServlet(TestTileServerConfig config) {
		this.config = config;
		try {
			md5 = MessageDigest.getInstance("MD5");
		} catch (NoSuchAlgorithmException e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	protected void service(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Utilities.sleep(config.delayMs);
		if (errorResponse(request, response)) {
			return;
		}
		super.service(request, new TestTileServerResponseWrapper(response, config.bytesPerSecond));
	}

	public boolean errorResponse(HttpServletRequest request, HttpServletResponse response) throws IOException {
		if (config.errorRate == 0) {
			return false;
		}
		if (config.errorOnUrl) {
			String url = request.getRequestURL() + request.getQueryString();
			byte[] digest = md5.digest(url.getBytes());
			int hash = Math.abs(digest[4] % 100);
			LOG.debug("{} -> {}>{}?", url, hash, config.errorRate);
			if (hash > config.errorRate) {
				return false;
			}
		} else {
			int rnd = RND.nextInt(100);
			if (rnd > config.errorRate) {
				return false;
			}
		}
		response.sendError(404);
		LOG.debug("Error response sent");
		return true;
	}

}
