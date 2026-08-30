package mobac.mapsources.impl;

import mobac.program.interfaces.MapSource;

public abstract class AbstractMapSource implements MapSource {

	protected String displayName;

	@Override
	public String getDisplayName() {
		return displayName;
	}

	@Override
	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	@Override
	public String toString() {
		if (displayName != null) {
			return displayName;
		}
		return getName();
	}
}
