package mobac.tools.testtileserver.io;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;

public class TestTileServerResponseWrapper extends HttpServletResponseWrapper {

	private static final Logger LOG = LoggerFactory.getLogger(TestTileServerResponseWrapper.class);

	private final int bytesPerSec;

	public TestTileServerResponseWrapper(HttpServletResponse response, int bytesPerSec) {
		super(response);
		this.bytesPerSec = bytesPerSec;
	}

	@Override
	public ServletOutputStream getOutputStream() throws IOException {
		ServletOutputStream outputStream = super.getOutputStream();
		if (bytesPerSec > 0) {
			LOG.debug("Throttling output stream to {} bytes per second", bytesPerSec);
			return new ThrottledOutputStream(outputStream, bytesPerSec);
		}
		return outputStream;
	}
}
