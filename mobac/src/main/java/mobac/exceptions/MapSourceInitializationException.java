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
package mobac.exceptions;

import mobac.program.interfaces.MapSource;

public class MapSourceInitializationException extends Exception {

	public MapSourceInitializationException(MapSource mapSource, String message) {
		super(getExceptionMessage(mapSource, message));
	}

	public MapSourceInitializationException(MapSource mapSource, Throwable cause) {
		super(getExceptionMessage(mapSource, cause != null ? cause.getMessage() : null), cause);
	}

	public MapSourceInitializationException(MapSource mapSource, String message, Throwable cause) {
		super(getExceptionMessage(mapSource, message), cause);
	}

	public static String getExceptionMessage(MapSource mapSource, String msg) {
		String result = mapSource.getClass().getSimpleName() + ": " + mapSource.getName();
		if (msg != null) {
			result += " - " + msg;
		}
		return result;
	}
}
