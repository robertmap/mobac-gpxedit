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
package mobac.mapsources;

import mobac.program.download.MobacSSLHelper;
import mobac.program.download.MobacPooledHttpClientManager;
import mobac.program.interfaces.HttpMapSource;
import mobac.program.interfaces.MapSourceListener;
import mobac.program.model.Settings;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import java.io.IOException;

public abstract class AbstractHttpMapSourceBase implements HttpMapSource {
	protected static final SSLContext SSL_CONTEXT = MobacSSLHelper.createSSLContext(null);
	protected static final SSLSocketFactory SSL_SOCKET_FACTORY = SSL_CONTEXT.getSocketFactory();

	protected final Logger log = LoggerFactory.getLogger(this.getClass());

	@Override
	public void prepareRequest(ClassicRequestBuilder requestBuilder) {
		Settings settings = Settings.getInstance();
		if (requestBuilder.getFirstHeader("User-Agent") == null) {
			requestBuilder.setHeader("User-Agent", settings.getUserAgent());
		}
		if (requestBuilder.getFirstHeader("Accept") == null) {
			requestBuilder.setHeader("Accept", settings.getHttpAccept());
		}
		if (Thread.currentThread() instanceof MapSourceListener mapSourceListener) {
			mapSourceListener.tileDownloadStarted(String.valueOf(requestBuilder.getUri()));
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public CloseableHttpResponse executeRequest(ClassicHttpRequest request) throws IOException {
		Settings settings = Settings.getInstance();
		RequestConfig requestConfig = RequestConfig.custom()
				.setConnectTimeout(Timeout.ofSeconds(settings.httpConnectionTimeout))
				.setResponseTimeout(Timeout.ofSeconds(settings.httpReadTimeout)).build();
		HttpClientContext context = HttpClientContext.create();
		context.setRequestConfig(requestConfig);
		return MobacPooledHttpClientManager.getClient(getSslContext()).execute(request, context);
	}

	protected SSLContext getSslContext() {
		return SSL_CONTEXT;
	}

}
