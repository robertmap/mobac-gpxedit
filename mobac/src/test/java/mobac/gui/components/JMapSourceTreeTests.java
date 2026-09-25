package mobac.gui.components;

import mobac.program.interfaces.MapSource;
import mobac.program.interfaces.MapSpace;
import mobac.program.model.MapSourceLoaderInfo;
import mobac.program.model.Settings;
import mobac.program.model.TileImageType;
import org.junit.jupiter.api.Test;

import javax.swing.tree.TreeNode;
import java.awt.Color;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class JMapSourceTreeTests {

	@Test
	public void sameFolderNamesInDifferentBranchesAreNotMerged() throws Exception {
		Path tempDir = Files.createTempDirectory("mobac-tree-");
		Field mapSourcesDirectoryField = Settings.Directories.class.getDeclaredField("mapSourcesDirectory");
		mapSourcesDirectoryField.setAccessible(true);
		mapSourcesDirectoryField.set(Settings.getInstance().directories, tempDir.toString());

		MapSource left = new TestMapSource("left", tempDir.resolve("A/shared/left.xml").toFile());
		MapSource right = new TestMapSource("right", tempDir.resolve("B/shared/right.xml").toFile());

		JMapSourceTree tree = new JMapSourceTree(List.of(left, right));
		TreeNode root = (TreeNode) tree.getModel().getRoot();
		assertEquals(2, root.getChildCount());
		assertEquals("A", root.getChildAt(0).toString());
		assertEquals("B", root.getChildAt(1).toString());
		assertEquals("shared", root.getChildAt(0).getChildAt(0).toString());
		assertEquals("shared", root.getChildAt(1).getChildAt(0).toString());
		assertEquals("left", root.getChildAt(0).getChildAt(0).getChildAt(0).toString());
		assertEquals("right", root.getChildAt(1).getChildAt(0).getChildAt(0).toString());
	}

	private static final class TestMapSource implements MapSource {
		private final String name;
		private final MapSourceLoaderInfo loaderInfo;

		private TestMapSource(String name, File sourceFile) {
			this.name = name;
			this.loaderInfo = new MapSourceLoaderInfo(MapSourceLoaderInfo.LoaderType.XML, sourceFile);
		}

		@Override
		public int getMaxZoom() {
			return 0;
		}

		@Override
		public int getMinZoom() {
			return 0;
		}

		@Override
		public String getName() {
			return name;
		}

		@Override
		public String getDisplayName() {
			return name;
		}

		@Override
		public void setDisplayName(String displayName) {
		}

		@Override
		public byte[] getTileData(int zoom, int x, int y, LoadMethod loadMethod) {
			return new byte[0];
		}

		@Override
		public java.awt.image.BufferedImage getTileImage(int zoom, int x, int y, LoadMethod loadMethod) {
			return new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_RGB);
		}

		@Override
		public TileImageType getTileImageType() {
			return TileImageType.PNG;
		}

		@Override
		public MapSpace getMapSpace() {
			return null;
		}

		@Override
		public Color getBackgroundColor() {
			return Color.WHITE;
		}

		@Override
		public MapSourceLoaderInfo getLoaderInfo() {
			return loaderInfo;
		}

		@Override
		public void setLoaderInfo(MapSourceLoaderInfo loaderInfo) {
		}

		@Override
		public String toString() {
			return name;
		}
	}
}
