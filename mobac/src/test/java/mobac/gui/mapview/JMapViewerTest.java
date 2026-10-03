package mobac.gui.mapview;

import mobac.mapsources.impl.Debug256MapSource;
import mobac.mapsources.impl.Debug512MapSource;
import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class JMapViewerTest {

	@Test
	public void shouldKeepCenterCoordinateWhenSwitchingMapSources() {
		JMapViewer viewer = new JMapViewer(new Debug256MapSource(), 1);
		viewer.setSize(new Dimension(800, 600));
		viewer.setDisplayPositionByLatLon(40.441721, -3.763161, 12);

		Point2D.Double before = viewer.getPosition();
		viewer.setMapSource(new Debug512MapSource());
		Point2D.Double after = viewer.getPosition();

		assertEquals(before.x, after.x, 0.0005);
		assertEquals(before.y, after.y, 0.0005);
	}
}
