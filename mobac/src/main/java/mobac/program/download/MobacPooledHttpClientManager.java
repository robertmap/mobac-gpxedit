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
package mobac.program.download;

import mobac.program.model.ProxyType;
import mobac.program.model.Settings;
import org.apache.hc.client5.http.auth.AuthScope;
import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.ClientTlsStrategyBuilder;
import org.apache.hc.client5.http.ssl.TlsSocketStrategy;
import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.pool.PoolConcurrencyPolicy;
import org.apache.hc.core5.util.TimeValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.SSLContext;
import java.util.IdentityHashMap;
import java.util.Map;

public final class MobacPooledHttpClientManager {
	private static final Logger log = LoggerFactory.getLogger(MobacPooledHttpClientManager.class);

	private static final int DEFAULT_TIMEOUT_KEEPALIVE_SECONDS = 30;

	private static final int MAX_TOTAL_CONNECTIONS = 200;
	private static final int MAX_CONNECTIONS_PER_ROUTE = 50;
	private static final Map<SSLContext, CloseableHttpClient> CLIENTS_BY_SSL_CONTEXT = new IdentityHashMap<>();

	private MobacPooledHttpClientManager() {
	}

	public static CloseableHttpClient getClient(SSLContext sslContext) {
		synchronized (CLIENTS_BY_SSL_CONTEXT) {
			CloseableHttpClient client = CLIENTS_BY_SSL_CONTEXT.get(sslContext);
			if (client != null) {
				return client;
			}
			CloseableHttpClient newClient = createClient(sslContext);
			CLIENTS_BY_SSL_CONTEXT.put(sslContext, newClient);
			return newClient;
		}
	}

	private static CloseableHttpClient createClient(SSLContext sslContext) {
		TlsSocketStrategy tlsStrategy = ClientTlsStrategyBuilder.create().setSslContext(sslContext).buildClassic();
		PoolingHttpClientConnectionManager connectionManager = PoolingHttpClientConnectionManagerBuilder.create()
				.setTlsSocketStrategy(tlsStrategy) //
				.setPoolConcurrencyPolicy(PoolConcurrencyPolicy.LAX) //
				.build();
		connectionManager.setMaxTotal(MAX_TOTAL_CONNECTIONS);
		connectionManager.setDefaultMaxPerRoute(MAX_CONNECTIONS_PER_ROUTE);

		HttpClientBuilder builder = HttpClients.custom() //
				.setConnectionManager(connectionManager) //
				.disableRedirectHandling() //
				.evictExpiredConnections() //
				.evictIdleConnections(TimeValue.ofSeconds(DEFAULT_TIMEOUT_KEEPALIVE_SECONDS))
				.setUserAgent(Settings.getInstance().getUserAgent());

		configureProxy(builder);
		return builder.build();
	}

	private static void configureProxy(HttpClientBuilder builder) {
		Settings settings = Settings.getInstance();
		String proxyHost = settings.getCustomProxyHost();
		String proxyPort = settings.getCustomProxyPort();
		String proxyUser = settings.getCustomProxyUserName();
		String proxyPassword = settings.getCustomProxyPassword();

		ProxyType proxyType = settings.getProxyType();
		switch (proxyType) {
			case SYSTEM :
				setProxy(builder, System.getProperty("http.proxyHost"), System.getProperty("http.proxyPort", "80"));
				break;
			case APP_SETTINGS :
				setProxy(builder, System.getProperty("http.proxyHost"), System.getProperty("http.proxyPort"));
				break;
			case CUSTOM :
				setProxy(builder, proxyHost, proxyPort);
				break;
			case CUSTOM_W_AUTH :
				HttpHost httpHost = setProxy(builder, proxyHost, proxyPort);
				if (httpHost != null) {
					BasicCredentialsProvider credentialsProvider = new BasicCredentialsProvider();
					credentialsProvider.setCredentials(new AuthScope(httpHost), new UsernamePasswordCredentials(
							proxyUser, proxyPassword == null ? null : proxyPassword.toCharArray()));
					builder.setDefaultCredentialsProvider(credentialsProvider);
				}
				break;
			default :
				break;
		}
	}

	private static HttpHost setProxy(HttpClientBuilder builder, String proxyHost, String proxyPort) {
		if (proxyHost == null || proxyHost.isBlank() || proxyPort == null || proxyPort.isBlank()) {
			return null;
		}
		try {
			HttpHost httpHost = new HttpHost("http", proxyHost, Integer.parseInt(proxyPort));
			builder.setProxy(httpHost);
			return httpHost;
		} catch (NumberFormatException e) {
			log.error("Invalid proxy port: {}", proxyPort, e);
			return null;
		}
	}

	public static void clearCachedClients() {
		synchronized (CLIENTS_BY_SSL_CONTEXT) {
			CLIENTS_BY_SSL_CONTEXT.clear();
		}
	}
}
