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
package mobac.mapsources;

import mobac.mapsources.custom.StandardMapSourceLayer;
import mobac.mapsources.impl.DebugLocalMapSource;
import mobac.mapsources.impl.DebugMapSource;
import mobac.mapsources.impl.DebugRandomLocalMapSource;
import mobac.mapsources.impl.DebugTransparentLocalMapSource;
import mobac.mapsources.impl.SimpleMapSource;
import mobac.mapsources.loader.BeanShellMapSourceLoader;
import mobac.mapsources.loader.CustomMapSourceLoader;
import mobac.mapsources.loader.IntelliJMapPackLoader;
import mobac.mapsources.loader.MapPackManager;
import mobac.program.interfaces.MapSource;
import mobac.program.model.Settings;
import mobac.utilities.I18nUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JOptionPane;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

public class DefaultMapSourcesManager extends MapSourcesManager {

	private final Logger log = LoggerFactory.getLogger(DefaultMapSourcesManager.class);

	/**
	 * All map sources visible to the user independent of it is enabled or disabled
	 */
	private final LinkedHashMap<String, MapSource> allMapSources = new LinkedHashMap<>(50);

	/**
	 * All means all visible map sources to the user plus all layers of multi-layer
	 * map sources
	 */
	private final HashMap<String, MapSource> allAvailableMapSources = new HashMap<>(50);

	/**
	 * Maps map(displayName to mapSource) for all map sources. This is used to
	 * detect duplicate display names and to show the display name in the map source
	 * selection dialog
	 */
	private final HashMap<String, MapSource> displayNameToMap = new HashMap<>(50);

	private final AtomicInteger mapSourceRenameCounter = new AtomicInteger();

	public DefaultMapSourcesManager() {
		// Check for user specific configuration of mapsources directory
	}

	public static void initialize() {
		DefaultMapSourcesManager manager = new DefaultMapSourcesManager();
		INSTANCE = manager;
		manager.loadMapSources();
	}

	public static void initializeIntelliJMapPacksOnly() {
		DefaultMapSourcesManager manager = new DefaultMapSourcesManager();
		INSTANCE = manager;
		manager.loadMapPacksIntelliJMode();
	}

	protected void loadMapSources() {
		try {
			boolean devMode = Settings.getInstance().devMode;
			addMapSource(new MapsforgeMapSource()); // simple world map overview
			if (devMode) {
				addMapSource(new DebugMapSource());
				addMapSource(new DebugLocalMapSource());
				addMapSource(new DebugTransparentLocalMapSource());
				addMapSource(new DebugRandomLocalMapSource());
			}
			File mapSourcesDir = Settings.getInstance().getMapSourcesDirectory();
			if (mapSourcesDir == null) {
				throw new RuntimeException("Map sources directory is not set");
			}
			if (!mapSourcesDir.isDirectory()) {
				JOptionPane.showMessageDialog(null,
						String.format(I18nUtils.localizedStringForKey("msg_environment_mapsrc_dir_not_exist"),
								mapSourcesDir.getAbsolutePath()),
						I18nUtils.localizedStringForKey("Error"), JOptionPane.ERROR_MESSAGE);
				return;
			}
			try {
				MapPackManager mpm = new MapPackManager(mapSourcesDir);
				mpm.installUpdates();
				if (!loadMapPacksIntelliJMode()) {
					mpm.loadMapPacks(this);
				}
			} catch (Exception e) {
				throw new RuntimeException("Failed to load map packs: " + e.getMessage(), e);
			}

			// Always load custom BSH map sources first. This allows to use them in custom
			// multi-layer map sources.
			BeanShellMapSourceLoader bsmsl = new BeanShellMapSourceLoader(this, mapSourcesDir);
			bsmsl.loadBeanShellMapSources();

			CustomMapSourceLoader cmsl = new CustomMapSourceLoader(this, mapSourcesDir);
			cmsl.loadCustomMapSources();

		} finally {
			// If no map sources are available load the simple map source which shows the
			// informative message
			if (allMapSources.isEmpty()) {
				addMapSource(new SimpleMapSource());
			}
		}
	}

	private boolean loadMapPacksIntelliJMode() {
		IntelliJMapPackLoader empl;
		try {
			empl = new IntelliJMapPackLoader(this);
			return empl.loadMapPacks();
		} catch (IOException e) {
			log.error("Failed to load map packs directly from classpath");
		}
		return false;
	}

	public void addMapSource(MapSource mapSource) {
		if (mapSource instanceof StandardMapSourceLayer standardMapSourceLayer) {
			mapSource = standardMapSourceLayer.getMapSource();
		}
		addMapSourceAndCheckInternal(mapSource, true);
		if (mapSource instanceof AbstractMultiLayerMapSource multiLayerMapSource) {
			for (MapSource layerMapSource : multiLayerMapSource) {
				if (layerMapSource instanceof StandardMapSourceLayer standardMapSourceLayer) {
					continue; // Skip standard map source layers, they are loaded elsewhere
				}
				if (layerMapSource.getName() == null || layerMapSource.getName().isEmpty()) {
					continue; // ignore map source layers without name
				}
				addMapSourceAndCheckInternal(layerMapSource, false);
			}
		}
	}

	private void addMapSourceAndCheckInternal(MapSource mapSource, boolean available) {
		log.debug("addMapSource: {} ({})", mapSource.getName(), mapSource.getClass().getSimpleName());
		String mapSourceName = mapSource.getName();

		MapSource nameCollision = allMapSources.put(mapSourceName, mapSource);
		if (nameCollision != null && mapSource != nameCollision) {
			String sourceFile1 = mapSource.getLoaderInfo() != null
					? mapSource.getLoaderInfo().getSourceFile().getAbsolutePath()
					: "unknown";
			String sourceFile2 = nameCollision.getLoaderInfo() != null
					? nameCollision.getLoaderInfo().getSourceFile().getAbsolutePath()
					: "unknown";

			log.error("Duplicate map source name: {}:\n\tmap source 1: {} - {}\n\tmap source 2: {} - {}", mapSourceName,
					mapSource.getClass().getSimpleName(), sourceFile1, nameCollision.getClass().getSimpleName(),
					sourceFile2);
			JOptionPane.showMessageDialog(null,
					String.format(I18nUtils.localizedStringForKey("msg_environment_error_duplicate_map_source"),
							mapSourceName, mapSource.getLoaderInfo().getSourceFile()),
					I18nUtils.localizedStringForKey("Error"), JOptionPane.ERROR_MESSAGE);
			return;
		}

		if (!available) {
			return;
		}
		allAvailableMapSources.put(mapSourceName, mapSource);
		String mapSourceDisplayName = mapSource.getDisplayName();
		if (mapSourceDisplayName == null) {
			mapSourceDisplayName = mapSourceName;
		}
		MapSource displayNameCollision = displayNameToMap.get(mapSourceDisplayName);
		if (displayNameCollision != null && mapSource != displayNameCollision) {
			String append;
			if (mapSource.getLoaderInfo() != null) {
				append = mapSource.getLoaderInfo().getSourceFile().getName();
			} else {
				append = String.valueOf(mapSourceRenameCounter.getAndIncrement());
			}
			mapSourceDisplayName = String.format("%s (%s)", mapSourceDisplayName, append);
			while (displayNameToMap.containsKey(mapSourceDisplayName)) {
				append = String.valueOf(mapSourceRenameCounter.getAndIncrement());
				mapSourceDisplayName = String.format("%s (%s)", mapSourceDisplayName, append);
			}
			mapSource.setDisplayName(mapSourceDisplayName);
		}
		displayNameToMap.put(mapSourceDisplayName, mapSource);
	}

	@Override
	public List<MapSource> getAllAvailableMapSources() {
		return new ArrayList<>(allAvailableMapSources.values());
	}

	@Override
	public List<MapSource> getAllMapSources() {
		return new ArrayList<>(allMapSources.values());
	}

	@Override
	public List<MapSource> getAllLayerMapSources() {
		List<MapSource> all = getAllMapSources();
		TreeSet<MapSource> uniqueSources = new TreeSet<>(Comparator.comparing(MapSource::getName));
		for (MapSource ms : all) {
			if (ms instanceof AbstractMultiLayerMapSource multiLayerMapSource) {
				for (MapSource layerMapSource : multiLayerMapSource) {
					uniqueSources.add(layerMapSource);
				}
			} else {
				uniqueSources.add(ms);
			}
		}
		return new ArrayList<>(uniqueSources);
	}

	@Override
	public List<MapSource> getEnabledOrderedMapSources() {
		List<MapSource> mapSources = new ArrayList<>(allMapSources.size());

		List<String> enabledMapSources = Settings.getInstance().mapSourcesEnabled;
		TreeSet<String> notEnabledMapSources = new TreeSet<>(allMapSources.keySet());
		enabledMapSources.forEach(notEnabledMapSources::remove);
		for (String mapSourceName : enabledMapSources) {
			MapSource ms = getSourceByName(mapSourceName);
			if (ms != null) {
				mapSources.add(ms);
			}
		}
		// remove all disabled map sources, so we get those that are neither enabled nor
		// disabled
		Settings.getInstance().mapSourcesDisabled.forEach(notEnabledMapSources::remove);
		for (String mapSourceName : notEnabledMapSources) {
			MapSource ms = getSourceByName(mapSourceName);
			if (ms != null) {
				mapSources.add(ms);
			}
		}
		if (mapSources.isEmpty()) {
			mapSources.add(new SimpleMapSource());
		}
		return mapSources;
	}

	@Override
	public List<MapSource> getDisabledMapSources() {
		List<String> disabledMapSources = Settings.getInstance().mapSourcesDisabled;
		List<MapSource> mapSources = new ArrayList<>(disabledMapSources.size());
		for (String mapSourceName : disabledMapSources) {
			MapSource ms = getSourceByName(mapSourceName);
			if (ms != null) {
				mapSources.add(ms);
			}
		}
		return mapSources;
	}

	@Override
	public MapSource getDefaultMapSource() {
		MapSource ms = getSourceByName("DefaultMapSource");// DEFAULT;
		if (ms != null) {
			return ms;
		}
		// Fallback: return first
		return allMapSources.values().iterator().next();
	}

	@Override
	public MapSource getSourceByName(String name) {
		return allAvailableMapSources.get(name);
	}

	@Override
	public void reloadMapSources() {
		allMapSources.clear();
		allAvailableMapSources.clear();
		displayNameToMap.clear();
		mapSourceRenameCounter.set(0);
		loadMapSources();
	}
}
