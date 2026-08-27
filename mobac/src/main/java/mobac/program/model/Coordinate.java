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
package mobac.program.model;

public class Coordinate {

	public static final int MILLISECOND = 1;
	public static final int SECOND = MILLISECOND * 1000;
	public static final int MINUTE = SECOND * 60;
	public static final int DEGREE = MINUTE * 60;

	public static int doubleToInt(double value) {
		int sign = value < 0 ? -1 : 1;
		double absValue = Math.abs(value);
		int degree = (int) absValue;
		double minuteValue = (absValue - degree) * 60d;
		int minute = (int) minuteValue;
		double secondValue = (minuteValue - minute) * 60d;
		int second = (int) secondValue;
		int millisecond = (int) ((secondValue - second) * 1000d);
		int coordinate = degree * DEGREE + minute * MINUTE + second * SECOND + millisecond * MILLISECOND;
		return sign * coordinate;
	}

	public static double intToDouble(int value) {
		int sign = value < 0 ? -1 : 1;
		int absValue = Math.abs(value);
		int degree = absValue / DEGREE;
		absValue %= DEGREE;
		int minute = absValue / MINUTE;
		absValue %= MINUTE;
		int second = absValue / SECOND;
		int millisecond = absValue % SECOND;

		double coordinate = degree + minute / 60d + second / 3600d + millisecond / 3600000d;
		return sign * coordinate;
	}

	public static int getDegree(int value) {
		return value / DEGREE;
	}

	public static int getMinute(int value) {
		return Math.abs(value) % DEGREE / MINUTE;
	}

	public static int getSecond(int value) {
		return Math.abs(value) % MINUTE / SECOND;
	}

	public static int getMillisecond(int value) {
		return Math.abs(value) % SECOND / MILLISECOND;
	}

}
