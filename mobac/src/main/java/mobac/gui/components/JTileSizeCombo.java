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
package mobac.gui.components;

import mobac.utilities.I18nUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.ComboBoxModel;
import javax.swing.DefaultComboBoxModel;
import java.util.List;

public class JTileSizeCombo extends JIntCombo {

	public static final int MIN = 50;
	public static final int MAX = 8192;
	private static final long serialVersionUID = 1L;
	private static final Integer DEFAULT = 256;
	private static final ComboBoxModel<Integer> TILE_SIZE_VALUES = getTileSizeValues();

	private static final Logger log = LoggerFactory.getLogger(JTileSizeCombo.class);

	private static ComboBoxModel<Integer> getTileSizeValues() {
		DefaultComboBoxModel<Integer> tileSizeValues = new DefaultComboBoxModel<>();

		for (Integer value : List.of(64, 128, DEFAULT, 512, 768, 1024, 1536, 2048, 3072, 4096, 5120, 6144, 7168,
				8192)) {
			tileSizeValues.addElement(value);
		}
		for (int i = 2048; i <= MAX; i += 1024) {
			tileSizeValues.addElement(i);
		}
		return tileSizeValues;
	}

	public JTileSizeCombo() {
		super(TILE_SIZE_VALUES, DEFAULT);
		setEditable(true);
		setEditor(new Editor());
		setMaximumRowCount(TILE_SIZE_VALUES.getSize());
		setSelectedItem(DEFAULT);
	}

	@Override
	protected void createEditorComponent() {
		editorComponent = new JIntField(MIN, MAX, 4, I18nUtils.localizedStringForKey("msg_invalid_tile_size"));
	}

}
