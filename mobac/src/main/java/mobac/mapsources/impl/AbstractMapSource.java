package mobac.mapsources.impl;

import jakarta.xml.bind.annotation.XmlElement;
import mobac.program.interfaces.MapSource;

public abstract class AbstractMapSource implements MapSource {

	@XmlElement(required = false)
	protected String displayName;

	@Override
	public String getDisplayName() {
		return displayName;
	}

	@Override
	public String toString() {
		if (displayName != null) {
			return displayName;
		}
		return getName();
	}
}
