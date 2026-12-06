package mobac.tools.testtileserver.io;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.ServletOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

/**
 * WARNING: This implementation is not thread safe!
 */
public class ThrottledOutputStream extends ServletOutputStream {

	private static final Logger LOG = LoggerFactory.getLogger(ThrottledOutputStream.class);

	private static final long NANO_1_SEC = TimeUnit.SECONDS.toNanos(1);

	private final OutputStream target;
	private final long bytesPerSecond;
	private long totalBytesWritten = 0;
	private final long startTime;

	public ThrottledOutputStream(OutputStream target, long bytesPerSecond) {
		this.target = target;
		this.bytesPerSecond = bytesPerSecond;
		this.startTime = System.nanoTime();
	}

	@Override
	public void write(int b) throws IOException {
		target.write(b);
		totalBytesWritten++;
		throttle();
	}

	@Override
	public void write(byte[] b, final int off, final int len) throws IOException {
		int chunk = 512;
		int remaining = len;
		int currentOffset = off;

		while (remaining > 0) {
			int toWrite = Math.min(chunk, remaining);
			LOG.trace("[{}] Writing {} bytes", Thread.currentThread().getId(), toWrite);
			target.write(b, currentOffset, toWrite);
			totalBytesWritten += toWrite;
			remaining -= toWrite;
			currentOffset += toWrite;
			throttle();
		}
	}

	private void throttle() throws IOException {
		if (bytesPerSecond <= 0) {
			return;
		}

		long elapsedTimeNano = System.nanoTime() - startTime;
		if (elapsedTimeNano == 0) {
			elapsedTimeNano = 1;
		}

		// Calculate the expected time the transmission should require
		long expectedTime = (totalBytesWritten * NANO_1_SEC) / bytesPerSecond;
		long sleepTime = expectedTime - elapsedTimeNano;

		// 10000000 ns = 10 msec
		if (sleepTime > 10_000_000) { // Only sleep, if it is worth it (minimization of overhead)
			try {
				Thread.sleep(TimeUnit.NANOSECONDS.toMillis(sleepTime));
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new IOException("Throttling interrupted", e);
			}
		}
	}

	@Override
	public void flush() throws IOException {
		target.flush();
	}

	@Override
	public void close() throws IOException {
		target.close();
	}
}
