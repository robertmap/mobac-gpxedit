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
package mobac.program.jaxb;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("CanBeFinal")
public class PolygonType {

	@XmlElement(name = "point")
	@XmlJavaTypeAdapter(PointAdapter.class)
	public List<Point> points;

	protected PolygonType() {
		points = new ArrayList<>(20);
	}

	public PolygonType(List<Point> points) {
		this.points = points;
	}

}
