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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.ComboBoxModel;
import javax.swing.DefaultComboBoxModel;
import java.awt.Color;

public class JMapSizeCombo extends JIntCombo {

	public static final int MIN = 10;
	public static final int MAX = Integer.MAX_VALUE;
	static final ComboBoxModel<Integer> MAP_SIZE_VALUES = getMapSizeValues();
	static final Integer DEFAULT = 32767;
	private static final long serialVersionUID = 1L;
	private static final Logger log = LoggerFactory.getLogger(JMapSizeCombo.class);

	private static ComboBoxModel<Integer> getMapSizeValues() {
		DefaultComboBoxModel<Integer> values = new DefaultComboBoxModel<>();
		values.addElement(128000);
		values.addElement(1048575);
		values.addElement(65536);
		values.addElement(DEFAULT);
		values.addElement(30000);
		values.addElement(25000);
		values.addElement(20000);
		values.addElement(15000);
		values.addElement(10000);
		values.addElement(2048);
		values.addElement(1024);
		return values;
	}

	public JMapSizeCombo() {
		super(MAP_SIZE_VALUES, DEFAULT);
		setEditable(true);
		setEditor(new Editor());
		setMaximumRowCount(MAP_SIZE_VALUES.getSize());
		setSelectedItem(DEFAULT);
	}

	@Override
	protected void createEditorComponent() {
		editorComponent = new JIntField(MIN, MAX, 4, "");
		editorComponent.setErrorColor(Color.ORANGE);
	}

}
