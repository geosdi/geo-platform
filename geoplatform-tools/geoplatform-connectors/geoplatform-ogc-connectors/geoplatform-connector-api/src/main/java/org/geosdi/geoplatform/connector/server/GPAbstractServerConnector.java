/*
 *
 *    geo-platform
 *    Rich webgis framework
 *    http://geo-platform.org
 *   ====================================================================
 *
 *   Copyright (C) 2008-2026 geoSDI Group (CNR IMAA - Potenza - ITALY).
 *
 *   This program is free software: you can redistribute it and/or modify it
 *   under the terms of the GNU General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version. This program is distributed in the
 *   hope that it will be useful, but WITHOUT ANY WARRANTY; without
 *   even the implied warranty of MERCHANTABILITY or FITNESS FOR
 *   A PARTICULAR PURPOSE. See the GNU General Public License
 *   for more details. You should have received a copy of the GNU General
 *   Public License along with this program. If not, see http://www.gnu.org/licenses/
 *
 *   ====================================================================
 *
 *   Linking this library statically or dynamically with other modules is
 *   making a combined work based on this library. Thus, the terms and
 *   conditions of the GNU General Public License cover the whole combination.
 *
 *   As a special exception, the copyright holders of this library give you permission
 *   to link this library with independent modules to produce an executable, regardless
 *   of the license terms of these independent modules, and to copy and distribute
 *   the resulting executable under terms of your choice, provided that you also meet,
 *   for each linked independent module, the terms and conditions of the license of
 *   that module. An independent module is a module which is not derived from or
 *   based on this library. If you modify this library, you may extend this exception
 *   to your version of the library, but you are not obligated to do so. If you do not
 *   wish to do so, delete this exception statement from your version.
 */
package org.geosdi.geoplatform.connector.server;

import org.apache.hc.client5.http.auth.CredentialsStore;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.DefaultHttpRequestRetryStrategy;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.io.HttpClientConnectionManager;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.client5.http.ssl.DefaultHostnameVerifier;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactory;
import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.http.impl.DefaultConnectionReuseStrategy;
import org.apache.hc.core5.http.impl.io.HttpRequestExecutor;
import org.apache.hc.core5.reactor.ssl.SSLBufferMode;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.geosdi.geoplatform.connector.server.config.GPPooledConnectorConfig;
import org.geosdi.geoplatform.connector.server.security.GPSecurityConnector;
import org.geosdi.geoplatform.support.httpclient.proxy.HttpClientProxyConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.google.common.base.Preconditions.checkArgument;
import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static java.net.URI.create;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder.create;
import static org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy.createSystemDefault;
import static org.apache.hc.client5.http.ssl.NoopHostnameVerifier.INSTANCE;
import static org.apache.hc.core5.util.TimeValue.of;

/**
 * @author Vincenzo Monteverde <vincenzo.monteverde@geosdi.org>
 * @author Giuseppe La Scaleia <giuseppe.lascaleia@geosdi.org>
 */
public abstract class GPAbstractServerConnector implements GPServerConnector {

    protected final Logger logger = LoggerFactory.getLogger(this.getClass());
    //
    private final AtomicBoolean dispose = new AtomicBoolean(FALSE);
    private final URL url;
    private final CredentialsStore credentialsStore = new BasicCredentialsProvider();
    private final GPSecurityConnector securityConnector;
    private final GPPooledConnectorConfig pooledConnectorConfig;
    private final HttpClientProxyConfiguration proxyConfiguration;
    private final SSLConnectionSocketFactory sslConnectionSocketFactory;
    private final DefaultClientTlsStrategy defaultClientTlsStrategy;
    private volatile CloseableHttpClient httpClient;

    /**
     * @param theUrl
     * @param theSecurityConnector
     */
    protected GPAbstractServerConnector(URL theUrl, GPSecurityConnector theSecurityConnector) {
        this(theUrl, theSecurityConnector, DEFAULT_POOLED, null, null);
    }

    /**
     * @param theUrl
     * @param theSecurityConnector
     * @param theProxyConfiguration
     */
    protected GPAbstractServerConnector(URL theUrl, GPSecurityConnector theSecurityConnector, HttpClientProxyConfiguration theProxyConfiguration) {
        this(theUrl, theSecurityConnector, DEFAULT_POOLED, theProxyConfiguration, null, null);
    }

    /**
     * @param theUrl
     * @param thePooledConnectorConfig
     */
    protected GPAbstractServerConnector(URL theUrl, GPPooledConnectorConfig thePooledConnectorConfig) {
        this(theUrl, null, thePooledConnectorConfig, null, null);
    }

    /**
     * @param theUrl
     * @param theSecurityConnector
     * @param thePooledConnectorConfig
     */
    protected GPAbstractServerConnector(URL theUrl, GPSecurityConnector theSecurityConnector, GPPooledConnectorConfig thePooledConnectorConfig) {
        this(theUrl, theSecurityConnector, thePooledConnectorConfig, null, null);
    }

    /**
     * @param theUrl
     * @param theSecurityConnector
     * @param thePooledConnectorConfig
     * @param theDefaultClientTlsStrategy
     */
    protected GPAbstractServerConnector(URL theUrl, GPSecurityConnector theSecurityConnector, GPPooledConnectorConfig thePooledConnectorConfig, DefaultClientTlsStrategy theDefaultClientTlsStrategy) {
        this(theUrl, theSecurityConnector, thePooledConnectorConfig, null, theDefaultClientTlsStrategy);
    }

    /**
     * @param theUrl
     * @param theSecurityConnector
     * @param thePooledConnectorConfig
     * @param theSslConnectionSocketFactory
     */
    protected GPAbstractServerConnector(URL theUrl, GPSecurityConnector theSecurityConnector, GPPooledConnectorConfig thePooledConnectorConfig, SSLConnectionSocketFactory theSslConnectionSocketFactory) {
        this(theUrl, theSecurityConnector, thePooledConnectorConfig, null, null);
    }

    /**
     * @param theUrl
     * @param theSecurityConnector
     * @param thePooledConnectorConfig
     * @param theProxyConfiguration
     */
    @Deprecated
    protected GPAbstractServerConnector(URL theUrl, GPSecurityConnector theSecurityConnector, GPPooledConnectorConfig thePooledConnectorConfig, HttpClientProxyConfiguration theProxyConfiguration, SSLConnectionSocketFactory theSslConnectionSocketFactory, DefaultClientTlsStrategy theDefaultClientTlsStrategy) {
        this.url = theUrl;
        this.securityConnector = theSecurityConnector;
        this.pooledConnectorConfig = ((thePooledConnectorConfig != null) ? thePooledConnectorConfig : DEFAULT_POOLED);
        this.proxyConfiguration = theProxyConfiguration;
        this.sslConnectionSocketFactory = theSslConnectionSocketFactory != null ? theSslConnectionSocketFactory : this.createDefaultSSLConnectionSocketFactory();
        this.defaultClientTlsStrategy = (theDefaultClientTlsStrategy != null) ? theDefaultClientTlsStrategy : this.createDefaultClientTlsStrategy();
    }

    /**
     * @param theUrl
     * @param theSecurityConnector
     * @param thePooledConnectorConfig
     * @param theProxyConfiguration
     */
    protected GPAbstractServerConnector(URL theUrl, GPSecurityConnector theSecurityConnector, GPPooledConnectorConfig thePooledConnectorConfig, HttpClientProxyConfiguration theProxyConfiguration, DefaultClientTlsStrategy theDefaultClientTlsStrategy) {
        this.url = theUrl;
        this.securityConnector = theSecurityConnector;
        this.pooledConnectorConfig = ((thePooledConnectorConfig != null) ? thePooledConnectorConfig : DEFAULT_POOLED);
        this.proxyConfiguration = theProxyConfiguration;
        this.sslConnectionSocketFactory = null;
        this.defaultClientTlsStrategy = (theDefaultClientTlsStrategy != null) ? theDefaultClientTlsStrategy : this.createDefaultClientTlsStrategy();
    }

    /**
     * @return {@link URL}
     */
    @Override
    public URL getURL() {
        return this.url;
    }

    /**
     * @return {@link GPSecurityConnector}
     */
    @Override
    public GPSecurityConnector getSecurityConnector() {
        return this.securityConnector;
    }

    /**
     * @return {@link URI}
     */
    @Override
    public URI getURI() {
        try {
            return this.url.toURI();
        } catch (URISyntaxException ex) {
            ex.printStackTrace();
            logger.warn("URISyntaxException @@@@@@@@@@@@@@@ {}", ex.getMessage());
            throw new IllegalStateException(ex);
        }
    }

    /**
     * @return {@link CloseableHttpClient}
     */
    @Override
    public CloseableHttpClient getClientConnection() {
        CloseableHttpClient result = this.httpClient;
        if (result == null) {
            synchronized (this) {
                result = this.httpClient;
                if (result == null) {
                    result = this.httpClient = ((this.proxyConfiguration != null)
                            ? (this.proxyConfiguration.isUseProxy() ? configureProxy() : createDefaultHttpClient())
                            : createDefaultHttpClient());
                }
            }
        }
        return result;
    }

    /**
     * @throws Exception
     */
    @Override
    public void dispose() throws Exception {
        if (this.dispose.compareAndSet(FALSE, TRUE)) {
            if (this.httpClient != null) {
                this.httpClient.close();
            }
            logger.debug("@@@@@@@@@@@@@@@@@@@@@@Called {}#dispose.\n", this);
        } else {
            logger.debug("#####################{} already disposed.\n", this);
        }
    }

    /**
     * @return {@link CredentialsStore}
     */
    @Override
    public CredentialsStore getCredentialsStore() {
        return this.credentialsStore;
    }

    /**
     * @return {@link  GPPooledConnectorConfig}
     */
    @Override
    public GPPooledConnectorConfig getPooledConnectorConfig() {
        return this.pooledConnectorConfig;
    }

    /**
     * <p>
     * Analyzes the url of the server by eliminating everything that comes after
     * the ? character </p>
     *
     * @param urlServer
     * @return String
     */
    protected static URL analyzesServerURL(String urlServer) {
        checkArgument((urlServer != null) && !(urlServer.trim().isEmpty()), "The Parameter urlServer must not be null or an empty string.");
        try {
            int index = urlServer.indexOf("?");
            return ((index != -1) ? create(urlServer.substring(0, index)).toURL() : create(urlServer).toURL());
        } catch (MalformedURLException ex) {
            ex.printStackTrace();
            throw new IllegalStateException(ex);
        }
    }

    /**
     * @return {@link CloseableHttpClient}
     */
    protected CloseableHttpClient configureProxy() {
        logger.debug("SetUp Proxy Configuration @@@@@@@@@@@@@@@@ {}\n", proxyConfiguration);
        String host = this.url.getHost();
        logger.debug("\n\n HOST TO MATCH ######################### {}\n\n", host);
        if (this.proxyConfiguration.matchServerURL(host)) {
            logger.debug("@@@@@@@@@@@ Skipping Proxy Configuration for Server : {}\n", host);
            return createDefaultHttpClient();
        } else {
            logger.debug("@@@@@@@@@@@@@@@ Setting UP Proxy Configuration for Server : {}\n", host);
            /**
             * TODO HERE THE CODE FOR PROXY AUTHENTICATION *
             */
            HttpHost proxy = new HttpHost(proxyConfiguration.getProxyUrl(), proxyConfiguration.getProxyPort());
            return HttpClients
                    .custom()
                    .setConnectionManager(createClientConnectionManager())
                    .setProxy(proxy)
                    .build();
        }
    }

    /**
     * @return {@link CloseableHttpClient}
     */
    protected CloseableHttpClient createDefaultHttpClient() {
        return HttpClients
                .custom()
                .setConnectionManagerShared(TRUE)
                .setConnectionReuseStrategy(new DefaultConnectionReuseStrategy())
                .setRequestExecutor(new HttpRequestExecutor())
                .setConnectionManager(createClientConnectionManager())
                .setDefaultRequestConfig(RequestConfig.custom()
                        .setConnectionRequestTimeout(this.pooledConnectorConfig.getRequestConnectionTimeout())
                        .setConnectionKeepAlive(this.pooledConnectorConfig.getConnectionKeepAlive())
                        .setRedirectsEnabled(this.pooledConnectorConfig.isRedirectsEnabled())
                        .setMaxRedirects(this.pooledConnectorConfig.getMaxRedirect())
                        .setCookieSpec(this.pooledConnectorConfig.getCookieSpec().toCookieSpec())
                        .build())
                .setDefaultCredentialsProvider(credentialsStore)
                .setRetryStrategy(new DefaultHttpRequestRetryStrategy(5, of(10L, SECONDS)))
                .build();
    }

    /**
     * @return {@link HttpClientConnectionManager}
     */
    protected HttpClientConnectionManager createClientConnectionManager() {
        return create()
                .setTlsSocketStrategy(this.defaultClientTlsStrategy)
                .setMaxConnTotal(this.pooledConnectorConfig.getMaxTotalConnections())
                .setMaxConnPerRoute(this.pooledConnectorConfig.getDefaultMaxPerRoute())
                .setDefaultConnectionConfig(ConnectionConfig.custom()
                        .setConnectTimeout(this.pooledConnectorConfig.getConnectionTimeout())
                        .build())
                .build();
    }

    /**
     * @return {@link DefaultClientTlsStrategy}
     */
    protected DefaultClientTlsStrategy createDefaultClientTlsStrategy()  {
        boolean customTls = !this.pooledConnectorConfig.getSupportedProtocols().isEmpty() || !this.pooledConnectorConfig.getSupportedCipherSuites().isEmpty();
        if (!this.pooledConnectorConfig.isInsecureTls()) {
            logger.debug("@@@@@@@@@@@@@@@@@@@ Using system-default (secure) TLS strategy for {}.\n", this.url);
            if (customTls) {
                try {
                    return this.createCustomClientTlsStrategy(SSLContext.getDefault(), new DefaultHostnameVerifier());
                } catch (Exception ex) {
                    logger.error("Error creating custom TLS strategy, falling back to system default. Cause : {}", ex.getMessage(), ex);
                }
            }
            return createSystemDefault();
        }
        logger.warn("@@@@@@@@@@@@@@@@@@@ INSECURE TLS enabled for {}: certificate validation and hostname verification are DISABLED (trust-all). Do NOT use in production.\n", this.url);
        try {
            SSLContextBuilder builder = new SSLContextBuilder();
            builder.loadTrustMaterial(null, (chain, authType) -> true);
            if (customTls) {
                return this.createCustomClientTlsStrategy(builder.build(), INSTANCE);
            }
            return  new DefaultClientTlsStrategy(builder.build(), INSTANCE);
        } catch (Exception ex) {
            logger.error("Error creating insecure (trust-all) TLS strategy, falling back to system default. Cause : {}", ex.getMessage(), ex);
        }
        return createSystemDefault();
    }

    /**
     * Crea la strategia TLS con i protocolli e le cipher suite indicati in {@link GPPooledConnectorConfig}:
     * quelle di default di Apache HttpClient escludono le suite DHE e CBC.
     *
     * @param theSslContext
     * @param theHostnameVerifier
     * @return {@link DefaultClientTlsStrategy}
     */
    private DefaultClientTlsStrategy createCustomClientTlsStrategy(SSLContext theSslContext, HostnameVerifier theHostnameVerifier) {
        List<String> protocols = this.pooledConnectorConfig.getSupportedProtocols();
        List<String> cipherSuites = this.pooledConnectorConfig.getSupportedCipherSuites();
        logger.debug("@@@@@@@@@@@@@@@@@@@ Using custom TLS strategy for {} with protocols : {} and cipher suites : {}.\n", this.url, protocols, cipherSuites);
        return new DefaultClientTlsStrategy(theSslContext, protocols.isEmpty() ? null : protocols.toArray(new String[0]),
                cipherSuites.isEmpty() ? null : cipherSuites.toArray(new String[0]), SSLBufferMode.STATIC, theHostnameVerifier);
    }

    /**
     * Deprecated use {@link GPAbstractServerConnector#createDefaultHttpClient()}
     * @return {@link SSLConnectionSocketFactory}
     */
    @Deprecated
    protected SSLConnectionSocketFactory createDefaultSSLConnectionSocketFactory()  {
        try {
            SSLContextBuilder builder = new SSLContextBuilder();
            builder.loadTrustMaterial(null, (chain, authType) -> true);
            return new SSLConnectionSocketFactory(builder.build(), NoopHostnameVerifier.INSTANCE);
        } catch (Exception ex) {
            logger.warn("#####################Error to createDefaultSSLConnectionSocketFactory cause : {}\n", ex.getMessage());
            ex.printStackTrace();
        }
        return SSLConnectionSocketFactory.getSocketFactory();
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final GPAbstractServerConnector other = (GPAbstractServerConnector) obj;
        return !(this.url != other.url && (this.url == null || !this.url.equals(other.url)));
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 79 * hash + (this.url != null ? this.url.hashCode() : 0);
        return hash;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName()
                + " {" + "Server Url = " + url
                + ", securityConnector = " + securityConnector + '}';
    }
}