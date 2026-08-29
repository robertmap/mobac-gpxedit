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
package mobac.utilities.file;

public final class FileSecurity {

	private FileSecurity() {
	}

	public static String sanitizeMapSourceName(String mapSourceName) {
		if (mapSourceName == null) {
			throw new RuntimeException("mapSourceName is null");
		}
		String sanitized = mapSourceName.trim();
		sanitized = sanitized.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]+", "_"); // replace invalid characters with
																				// underscore
		sanitized = sanitized.replaceAll("[.]{2,}", "_"); // two dots or more are replaced by a single underscore
		sanitized = sanitized.replaceAll("^[._]+|[._]+$", ""); // remove leading and trailing dots and underscores
		sanitized = sanitized.replaceAll("_+", "_"); // replace multiple underscores with a single underscore
		if (sanitized.isEmpty() || ".".equals(sanitized) || "..".equals(sanitized)) {
			throw new RuntimeException("mapSourceName is invalid");
		}
		return sanitized;
	}
}
