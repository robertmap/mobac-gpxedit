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

import mobac.program.model.Settings;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.ClientTlsStrategyBuilder;
import org.apache.hc.client5.http.ssl.TlsSocketStrategy;
import org.apache.hc.core5.pool.PoolConcurrencyPolicy;
import org.apache.hc.core5.util.TimeValue;

import javax.net.ssl.SSLContext;
import java.util.IdentityHashMap;
import java.util.Map;

public final class MobacPooledHttpClientManager {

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
		return HttpClients.custom() //
				.setConnectionManager(connectionManager) //
				.disableRedirectHandling() //
				.evictExpiredConnections() //
				.evictIdleConnections(TimeValue.ofSeconds(DEFAULT_TIMEOUT_KEEPALIVE_SECONDS))
				.setUserAgent(Settings.getInstance().getUserAgent()).build();
	}
}
