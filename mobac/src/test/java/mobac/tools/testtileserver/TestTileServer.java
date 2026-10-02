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
package mobac.tools.testtileserver;

import Acme.Serve.Serve;
import mobac.tools.testtileserver.servlets.AbstractTileGeneratorServlet;
import mobac.tools.testtileserver.servlets.AbstractTileServlet;
import mobac.tools.testtileserver.servlets.JpgTileGeneratorServlet;
import mobac.tools.testtileserver.servlets.PngFileTileServlet;
import mobac.tools.testtileserver.servlets.PngTileGeneratorServlet;
import mobac.tools.testtileserver.servlets.ShutdownServlet;
import mobac.utilities.Utilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.swing.JOptionPane;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.util.Properties;
import java.util.zip.Deflater;

/**
 * <p>
 * Provides a dummy HTTP server that returns a png for each request.
 * </p>
 * <p>
 * By default, JPEG images are returned. If the request path starts with "/png"
 * PNG images are returned instead.
 * <p>
 * For more image parameters via request parameters see
 * {@link AbstractTileGeneratorServlet} {@link JpgTileGeneratorServlet} and
 * {@link PngTileGeneratorServlet}.
 *
 * @author r_x
 */
public class TestTileServer extends Serve {

	private static final Logger LOG = LoggerFactory.getLogger(TestTileServer.class);

	private final int port;

	public TestTileServer(int port) {
		this.port = port;
		// setting aliases, for an optional file servlet
		PathTreeDictionary aliases = new PathTreeDictionary();
		setMappingTable(aliases);
		// setting properties for the server, and exchangeable Acceptors
		Properties properties = new Properties();

		properties.put("port", port);
		properties.put("z", "20"); // max number of created threads in a thread
		properties.put("keep-alive", Boolean.TRUE);
		properties.put("bind-address", "127.0.0.1");
		// pool
		properties.setProperty(Acme.Serve.Serve.ARG_NOHUP, "nohup");
		this.arguments = properties;

		Runtime.getRuntime().addShutdownHook(new ShutdownHook());
	}

	public static void stopOtherTileServer(int port) {
		try {
			HttpURLConnection c = Utilities.openURL("http://127.0.0.1:" + port + "/shutdown");
			c.setConnectTimeout(100);
			c.setRequestMethod("DELETE");
			c.connect();
			if (c.getResponseCode() == 202) {
				Thread.sleep(1000);
			}
			c.disconnect();
		} catch (SocketTimeoutException | ConnectException e) {
			// port is unused -> OK
		} catch (Exception e) {
			LOG.error("failed to stop other tile server instance on port {}: {}", port, e.getMessage());
		}
	}

	public static void main(String[] args) {
		try (FileInputStream fi = new FileInputStream("TestTileServer.properties")) {
			Properties prop = new Properties();
			prop.load(fi);
			System.getProperties().putAll(prop);
		} catch (IOException e) {
			JOptionPane.showMessageDialog(null,
					"Unable to load file DebugTileServer.properties: " + e.getMessage() + "\nUsing default values",
					"Error loading properties", JOptionPane.ERROR_MESSAGE);
		}
		int port = Integer.getInteger("TestHttpServer.port", 80);
		TestTileServer server = new TestTileServer(port);

		int errorRate = Integer.getInteger("TestHttpServer.errorRate", 0);
		boolean errorOnUrl = Boolean.getBoolean("TestHttpServer.errorOnSpecificUrls");
		int delay = Integer.getInteger("TestHttpServer.delay", 0);
		int bytesPerSec = Integer.getInteger("TestHttpServer.bytesPerSecond", 0);
		int pngCompression = Integer.getInteger("TestHttpServer.generatedPngCompression", Deflater.DEFAULT_COMPRESSION);

		TestTileServerConfig config = new TestTileServerConfig();
		config.errorRate = errorRate;
		config.errorOnUrl = errorOnUrl;
		config.delayMs = delay;
		config.bytesPerSecond = bytesPerSec;
		LOG.info("Error rate: {}", config.errorRate);
		LOG.info("Error on url: {}", config.errorOnUrl);
		LOG.info("Delay: {} ms", config.delayMs);
		LOG.info("Bytes per second: {}", config.bytesPerSecond);

		server.addServlet("/shutdown", new ShutdownServlet(server));
		int imageNum = Integer.getInteger("TestHttpServer.staticPngImage", 0);

		server.addServlet("/jpg", new JpgTileGeneratorServlet(config, 90));
		server.addServlet("/png", new PngTileGeneratorServlet(config, pngCompression));
		server.addServlet("/staticpng", new PngFileTileServlet(config, imageNum));
		server.addServlet("/", new JpgTileGeneratorServlet(config, 90));

		stopOtherTileServer(port);
		try {
			server.init();
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		server.serve();
	}

	public void start() {
		Thread t = new Thread(TestTileServer.this::serve);
		t.setDaemon(true);
		t.start();
	}

	public void stop() {
		try {
			notifyStop();
		} catch (Exception e) {
			// ignore
		}
		destroyAllServlets();
	}

	@Override
	public void log(String message) {
		LOG.debug(message);
	}

	@Override
	public void log(Exception e, String message) {
		LOG.error(message, e);
	}

	@Override
	public void log(String message, Throwable t) {
		LOG.error(message, t);
	}

	public void setTileServlet(AbstractTileServlet tileServlet) {
		Servlet oldServlet = getServlet("/");
		if (oldServlet != null) {
			unloadServlet(oldServlet);
		}
		addServlet("/", tileServlet);
	}

	public int getPort() {
		return port;
	}

	protected class ShutdownHook extends Thread {
		public void run() {
			TestTileServer.this.stop();
		}
	}

	public static class TestTileServerConfig {
		/**
		 * Error rate in percent [0..100]
		 */
		public int errorRate;
		public boolean errorOnUrl;
		public int delayMs;
		public int bytesPerSecond;
	}
}
