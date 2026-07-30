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

import mobac.utilities.HtmlStrip;
import mobac.utilities.imageio.ImageFormatDetector;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.commons.lang3.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DownloadFailedException extends IOException {

	private static final Logger log = LoggerFactory.getLogger(DownloadFailedException.class);

	private static final Pattern CHARSET = Pattern.compile("charset=([a-zA-Z0-9_\\-]+)", Pattern.CASE_INSENSITIVE);

	private final ConnectionDetails connectionDetails;
	private final byte[] responseData;
	private final boolean typeImage;

	public DownloadFailedException(String requestUrl, CloseableHttpResponse response) throws IOException {
		this(requestUrl, response, readResponseData(response), null);
	}

	public DownloadFailedException(String requestUrl, CloseableHttpResponse response, byte[] responseData) {
		this(requestUrl, response, responseData, null);
	}

	public DownloadFailedException(String requestUrl, CloseableHttpResponse response, byte[] responseData,
			Throwable cause) {
		this(ConnectionDetails.from(requestUrl, response), responseData, cause);
	}

	private DownloadFailedException(ConnectionDetails connectionDetails, byte[] responseData, Throwable cause) {
		super(getErrorMessage(connectionDetails.responseCode, connectionDetails.redirectLocation), cause);
		this.connectionDetails = connectionDetails;
		this.responseData = responseData;
		this.typeImage = ImageFormatDetector.getImageType(responseData) != null;
	}

	private static byte[] readResponseData(CloseableHttpResponse response) throws IOException {
		HttpEntity entity = response.getEntity();
		if (entity == null) {
			return null;
		}
		try (var in = entity.getContent()) {
			byte[] data = in.readAllBytes();
			if (data.length == 0) {
				return null;
			}
			return data;
		}
	}

	private static String getErrorMessage(int responseCode, String redirectLocation) {
		String msg = "HTTP error: " + responseCode;
		if (responseCode == 301 && redirectLocation != null) {
			msg += " new url=" + redirectLocation + " current url=";
		}
		return msg;
	}

	public int getHttpResponseCode() {
		return connectionDetails.responseCode;
	}

	public boolean isTypeImage() {
		return typeImage;
	}

	public byte[] getResponseData() {
		return responseData;
	}

	public String generateResponseErrorText() {
		try {
			String contentType = Objects.requireNonNullElse(this.connectionDetails.contentType, "");
			String payload = "";

			if (responseData != null
					&& Strings.CI.startsWithAny(contentType, "text/", "application/xml", "application/json")) {
				Matcher charsetMatcher = CHARSET.matcher(contentType);
				Charset contentCharset = StandardCharsets.UTF_8;
				try {
					if (charsetMatcher.find()) {
						contentCharset = Charset.forName(charsetMatcher.group(1));
					} else if (contentType.contains("html")) {
						String responseString = new String(responseData, StandardCharsets.UTF_8);
						charsetMatcher = CHARSET.matcher(responseString);
						if (charsetMatcher.find()) {
							contentCharset = Charset.forName(charsetMatcher.group(1));
						}
					}
				} catch (IllegalArgumentException e) {
					// ignore and continue with default charset
				}
				int contentTypeEnd = contentType.indexOf(';');
				if (contentTypeEnd > 0) {
					contentType = contentType.substring(0, contentTypeEnd).trim();
				}
				payload = new String(responseData, contentCharset);
				if (contentType.contains("html")) {
					payload = HtmlStrip.getInnerText(payload, "body");
					payload = HtmlStrip.getInnerText(payload, "html");
					payload = payload.replaceAll("<[^>]+>", " "); // remove all tags
					payload = payload.replaceAll("( *\\r?\\n *)+", "\n"); // simplify new-lines
					payload = payload.replaceAll("[ ]{2,}", " "); // simplify spaces
					log.debug("HTML text response: {}", payload);
				}
				payload = "\n" + payload;
			}
			return connectionDetails.url + "\n" + "> " + connectionDetails.responseCode + " "
					+ connectionDetails.responseMessage + "\ncontent type: " + connectionDetails.contentType + payload;
		} catch (Exception e) {
			log.error("Failed to generate response error text", e);
			return "Unknown error " + e.getClass().getSimpleName() + "\n" + e.getMessage();
		}
	}

	@Override
	public String getMessage() {
		return super.getMessage() + " " + connectionDetails.url;
	}

	private record ConnectionDetails(String url, int responseCode, String responseMessage, String contentType,
			String redirectLocation) {

		private static ConnectionDetails from(String requestUrl, CloseableHttpResponse response) {
			String contentType = null;
			if (response.getFirstHeader("Content-Type") != null) {
				contentType = response.getFirstHeader("Content-Type").getValue();
			}
			String location = null;
			if (response.getFirstHeader("Location") != null) {
				location = response.getFirstHeader("Location").getValue();
			}
			return new ConnectionDetails(requestUrl, response.getCode(), response.getReasonPhrase(), contentType,
					location);
		}
	}

}
