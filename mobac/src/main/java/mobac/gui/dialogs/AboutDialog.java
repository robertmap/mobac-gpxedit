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
package mobac.gui.dialogs;

import mobac.gui.MainGUI;
import mobac.program.ProgramInfo;
import mobac.utilities.GBC;
import mobac.utilities.I18nUtils;
import mobac.utilities.Utilities;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;

public class AboutDialog extends JDialog implements MouseListener {

	private final ImageIcon mobacLogo;

	public AboutDialog() throws HeadlessException {
		super(MainGUI.getMainGUI(), I18nUtils.localizedStringForKey("dlg_about_title"));
		mobacLogo = Utilities.loadResourceImageIcon("Splash.jpg");
		setLayout(new BorderLayout());
		setIconImages(MainGUI.MOBAC_ICONS);
		setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
		// setResizable(false);

		JPanel panel = new JPanel(new GridBagLayout()) {
			@Override
			public void paintComponent(Graphics g) {
				super.paintComponent(g);
				g.drawImage(mobacLogo.getImage(), 0, 0, null);
			}
		};
		panel.setBorder(BorderFactory.createEmptyBorder());
		panel.setBackground(Color.WHITE);
		GBC std = GBC.std();
		GBC eol = GBC.eol();
		std.insets(3, 3, 3, 3);
		eol.insets(3, 3, 3, 3);
		Dimension size = new Dimension(mobacLogo.getIconWidth(), mobacLogo.getIconHeight() + 30);
		panel.setPreferredSize(size);
		panel.setMinimumSize(size);
		panel.setMaximumSize(size);
		panel.setSize(size);

		JPanel infoPanel = new JPanel(new GridBagLayout());
		infoPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		// infoPanel.setBackground(Color.RED);
		infoPanel.setOpaque(false);
		infoPanel.add(new JLabel(I18nUtils.localizedStringForKey("dlg_about_version")), std);
		infoPanel.add(new JLabel(ProgramInfo.getVersion()), eol);
		infoPanel.add(new JLabel(I18nUtils.localizedStringForKey("dlg_about_program_version")), std);
		infoPanel.add(new JLabel(ProgramInfo.getRevisionStr()), eol);
		infoPanel.add(new JLabel("Java Runtime:"), std);
		infoPanel.add(new JLabel(System.getProperty("java.vendor", "unknown")), eol);
		infoPanel.add(new JLabel("Java Runtime Version:"), std);
		infoPanel.add(new JLabel(System.getProperty("java.runtime.version", "unknown")), eol);
		GBC infoPanelConstraints = GBC.eol().anchor(GBC.SOUTHEAST);
		infoPanelConstraints.weightx = 1.0;
		infoPanelConstraints.weighty = 1.0;
		panel.add(infoPanel, infoPanelConstraints);

		add(panel, BorderLayout.CENTER);
		pack();
		Dimension dim = Toolkit.getDefaultToolkit().getScreenSize();
		setLocation((dim.width - getWidth()) / 2, (dim.height - getHeight()) / 2);

		addMouseListener(this);
	}

	public static void main(String[] args) {
		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
			ProgramInfo.initialize(); // Load revision info
			JDialog dlg = new AboutDialog();
			dlg.setVisible(true);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void mouseClicked(MouseEvent e) {
		setVisible(false);
	}

	public void mousePressed(MouseEvent e) {
	}

	public void mouseReleased(MouseEvent e) {
	}

	public void mouseEntered(MouseEvent e) {
	}

	public void mouseExited(MouseEvent e) {
	}
}
