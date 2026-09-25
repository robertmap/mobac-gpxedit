package mobac.mapsources;

import mobac.exceptions.MapSourceInitializationException;
import org.mapsforge.map.rendertheme.StreamRenderTheme;

import java.io.InputStream;

public class MapsforgeWorld extends MapsforgeMapSource {

	private static final String NAME = "MapsforgeWorld";
	private static final String DISPLAY_NAME = "Mapsforge World";

	public MapsforgeWorld() {
	}

	@Override
	public void initialize() throws MapSourceInitializationException {
		InputStream in = MapsforgeWorld.class.getResourceAsStream("/mobac/resources/mapsources/mapsforge-world.xml");
		if (in == null) {
			throw new MapSourceInitializationException(this, "MapsforgeWorld resource not found!");
		}
		this.xmlRenderTheme = new StreamRenderTheme("", in);
		super.initialize();
	}

	@Override
	public String getName() {
		return NAME;
	}

	@Override
	public String getDisplayName() {
		return DISPLAY_NAME;
	}
}
