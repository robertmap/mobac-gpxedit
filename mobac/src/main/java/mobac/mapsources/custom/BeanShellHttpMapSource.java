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
package mobac.mapsources.custom;

import bsh.BshMethod;
import bsh.EvalError;
import bsh.Interpreter;
import bsh.UtilEvalError;
import jakarta.xml.bind.UnmarshalException;
import mobac.exceptions.MapSourceInitializationException;
import mobac.exceptions.TileException;
import mobac.gui.mapview.PreviewMap;
import mobac.mapsources.AbstractHttpMapSource;
import mobac.mapsources.mapspace.MapSpaceFactory;
import mobac.mapsources.mapspace.MercatorPower2MapSpace;
import mobac.program.download.MobacSSLHelper;
import mobac.program.interfaces.MapSpace;
import mobac.program.interfaces.ReloadableMapSource;
import mobac.program.jaxb.ColorAdapter;
import mobac.program.model.TileImageType;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import javax.net.ssl.SSLContext;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

public class BeanShellHttpMapSource extends AbstractHttpMapSource
		implements
			ReloadableMapSource<BeanShellHttpMapSource> {

	private static final Logger LOG = LoggerFactory.getLogger(BeanShellHttpMapSource.class);

	private static int NUM = 0;

	private final String bshMapName;

	private String code;

	private Interpreter interpreter;

	private boolean hasAddHeadersMethod;

	private Color backgroundColor = Color.BLACK;

	private boolean ignoreError = false;

	private SSLContext sslContext = AbstractHttpMapSource.SSL_CONTEXT;

	public BeanShellHttpMapSource(String code, String bshMapName) throws EvalError {
		super("", 0, 0, TileImageType.PNG, TileUpdate.None);
		this.bshMapName = bshMapName;
		this.code = code;
		name = "BeanShell map source " + NUM++;
		prepareInterpreter(code);
	}

	public static BeanShellHttpMapSource load(File f) throws EvalError, IOException {
		return new BeanShellHttpMapSource(FileUtils.readFileToString(f, StandardCharsets.UTF_8), f.getName());
	}

	protected void prepareInterpreter(String code) throws EvalError {
		interpreter = new Interpreter();
		interpreter.set("LOG", LOG);

		interpreter.eval("import mobac.program.interfaces.HttpMapSource.TileUpdate;");
		interpreter.eval("import java.net.HttpURLConnection;");
		interpreter.eval("import mobac.utilities.beanshell.*;");
		interpreter.eval(code);
		name = Objects.requireNonNullElse((String) interpreter.get("name"), name);
		displayName = (String) interpreter.get("displayName");

		if (interpreter.get("tileSize") instanceof Integer tileSize) {
			mapSpace = MapSpaceFactory.getInstance(tileSize, true);
		} else {
			mapSpace = MercatorPower2MapSpace.INSTANCE_256;
		}

		minZoom = Objects.requireNonNullElse((Integer) interpreter.get("minZoom"), 0);
		maxZoom = Objects.requireNonNullElse((Integer) interpreter.get("maxZoom"), PreviewMap.MAX_ZOOM);

		if (interpreter.get("tileType") instanceof String tileTypeStr) {
			tileType = TileImageType.getTileImageType(tileTypeStr);
		} else {
			throw new EvalError("tileType definition missing", null, null);
		}

		Object o = interpreter.get("tileUpdate");
		if (o != null) {
			tileUpdate = (TileUpdate) o;
		}

		o = interpreter.get("ignoreError");
		if (o != null) {
			if (o instanceof String) {
				ignoreError = Boolean.parseBoolean((String) o);
			} else if (o instanceof Boolean) {
				ignoreError = (Boolean) o;
			} else {
				throw new EvalError("Invalid type for \"ignoreError\": " + o.getClass(), null, null);
			}
		}

		if (interpreter.get("backgroundColor") instanceof String backgroundColorStr) {
			try {
				backgroundColor = ColorAdapter.parseColor(backgroundColorStr);
			} catch (UnmarshalException e) {
				throw new EvalError(e.getMessage(), null, null);
			}
		}

		if (interpreter.get("trustedPublicKeyHash") instanceof String trustedPublicKeyHash) {
			TreeSet<String> publicKeyHashes = new TreeSet<>();
			publicKeyHashes.add(trustedPublicKeyHash.toLowerCase());
			this.sslContext = MobacSSLHelper.createSSLContext(publicKeyHashes);
		}

		List<String> methodNames = Arrays.asList(interpreter.getNameSpace().getMethodNames());
		hasAddHeadersMethod = methodNames.contains("addHeaders");
		if (!hasAddHeadersMethod) {
			log.debug("Beanshell \"{}\" ({}) has no addHeaders method - addHeaders will not be called!", bshMapName,
					name);
		} else {
			// Compatibility workaround: change the addHeader argument type from
			// HttpURLConnection to the AddHeadersConnectionAdapter
			try {
				BshMethod addHeadersMethod = interpreter.getNameSpace().getMethod("addHeaders",
						new Class[]{HttpURLConnection.class});
				if (addHeadersMethod != null) {
					Class<?>[] paramTypes = addHeadersMethod.getParameterTypes();
					// modify the addHeaders method to our new argument type
					if (paramTypes.length == 1 && paramTypes[0] == HttpURLConnection.class) {
						paramTypes[0] = AddHeadersConnectionAdapter.class;
					}
				}
			} catch (UtilEvalError e) {
				throw new RuntimeException(e);
			}
		}
	}

	@Override
	public synchronized ClassicRequestBuilder getTileRequest(int zoom, int tilex, int tiley) throws IOException {
		try {
			String url = getTileUrl(zoom, tilex, tiley);
			if (url == null) {
				return null;
			}
			return ClassicRequestBuilder.get(url);
		} catch (Exception e) {
			log.error("", e);
			throw new IOException(e);
		}
	}

	@Override
	protected synchronized void prepareTileRequest(ClassicRequestBuilder requestBuilder) {
		if (!hasAddHeadersMethod) {
			return;
		}
		try {
			AddHeadersConnectionAdapter connAdapter = new AddHeadersConnectionAdapter(requestBuilder);
			interpreter.getNameSpace().invokeMethod("addHeaders", new Object[]{connAdapter}, interpreter);
		} catch (EvalError e) {
			log.error("{}: {}", e.getClass(), e.getMessage(), e);
			throw new RuntimeException(e);
		}
	}

	@Override
	protected SSLContext getSslContext() {
		return this.sslContext;
	}

	@Override
	public BufferedImage getTileImage(int zoom, int x, int y, LoadMethod loadMethod)
			throws IOException, TileException, InterruptedException {
		try {
			BufferedImage image = super.getTileImage(zoom, x, y, loadMethod);
			int tileSize = mapSpace.getTileSize();
			if (image.getHeight() != tileSize || image.getWidth() != tileSize) {
				log.error("Tile size is wrong: expected {}x{} got {}x{}", tileSize, tileSize, image.getWidth(),
						image.getHeight());
			}
			return image;
		} catch (Exception e) {
			if (ignoreError) {
				log.error("getTileImage ignored error: {}", e.toString());
				return null;
			}
			throw e;
		}
	}

	@Override
	public byte[] getTileData(int zoom, int x, int y, LoadMethod loadMethod)
			throws IOException, TileException, InterruptedException {
		try {
			return super.getTileData(zoom, x, y, loadMethod);
		} catch (Exception e) {
			if (ignoreError) {
				log.error("getTileData ignored error: {}", e.toString());
				return null;
			}
			throw e;
		}
	}

	public boolean testCode() throws IOException {
		return (getTileRequest(minZoom, 0, 0) != null);
	}

	public String getTileUrl(int zoom, int tilex, int tiley) {
		try {
			// interpreter.eval() doesn't seem to be thread safe
			// interpreter.getNameSpace().invokeMethod() doesn't make problems so there is a
			// good chance that it is thread safe.
			return (String) interpreter.getNameSpace().invokeMethod("getTileUrl", new Object[]{zoom, tilex, tiley},
					interpreter);
		} catch (EvalError e) {
			log.error("{}: {}", e.getClass(), e.getMessage(), e);
			throw new RuntimeException(e);
		}
	}

	@Override
	public void applyChangesFrom(BeanShellHttpMapSource reloadedMapSource) throws MapSourceInitializationException {
		if (!name.equals(reloadedMapSource.getName())) {
			throw new MapSourceInitializationException(this, "The map name has changed");
		}
		this.code = reloadedMapSource.code;
		try {
			prepareInterpreter(code);
		} catch (EvalError e) {
			throw new MapSourceInitializationException(this, e);
		}
	}

	@Override
	public MapSpace getMapSpace() {
		return mapSpace;
	}

	@Override
	public int getMaxZoom() {
		return maxZoom;
	}

	@Override
	public int getMinZoom() {
		return minZoom;
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public TileUpdate getTileUpdate() {
		return tileUpdate;
	}

	public Color getBackgroundColor() {
		return backgroundColor;
	}

	public static class AddHeadersConnectionAdapter {

		private final ClassicRequestBuilder requestBuilder;

		private AddHeadersConnectionAdapter(ClassicRequestBuilder requestBuilder) {
			this.requestBuilder = requestBuilder;
		}

		public void addRequestProperty(String key, String value) {
			requestBuilder.addHeader(key, value);
		}
	}

}
