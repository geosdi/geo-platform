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
package org.geosdi.geoplatform.connector.server.config;

import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.geosdi.geoplatform.connector.server.request.cookie.GPConnectorCookieSpec;

import java.util.List;

import static java.util.Collections.emptyList;

/**
 * @author Giuseppe La Scaleia - CNR IMAA geoSDI Group
 * @email giuseppe.lascaleia@geosdi.org
 */
public interface GPPooledConnectorConfig {

    /**
     * @return {@link Integer}
     */
    Integer getMaxTotalConnections();

    /**
     * @return {@link Integer}
     */
    Integer getDefaultMaxPerRoute();

    /**
     * @return {@link Timeout}
     */
    Timeout getConnectionTimeout();

    /**
     * @return {@link Timeout}
     */
    Timeout getRequestConnectionTimeout();

    /**
     * @return {@link  Timeout}
     */
    Timeout getResponseConnectionTimeout();

    /**
     * @return {@link TimeValue}
     */
    TimeValue getConnectionKeepAlive();

    /**
     * @return {@link Integer}
     */
    Integer getMaxRedirect();

    /**
     * @return {@link Boolean}
     */
    Boolean isRedirectsEnabled();

    /**
     * @return {@link GPConnectorCookieSpec}
     */
    GPConnectorCookieSpec getCookieSpec();

    /**
     * When {@link Boolean#TRUE} the connector accepts any TLS certificate and skips hostname
     * verification (trust-all). This is <b>insecure</b> and exposes the client to MITM attacks:
     * enable it only for trusted environments (e.g. servers with self-signed certificates).
     * When {@link Boolean#FALSE} the JVM system default trust material and hostname verification
     * are used.
     *
     * @return {@link Boolean}
     */
    Boolean isInsecureTls();

    /**
     * Protocolli TLS (per esempio {@code TLSv1.2}) che il connector propone al server. Se la lista e' vuota
     * si usano quelli di default di Apache HttpClient.
     *
     * @return {@link List} of {@link String}
     */
    default List<String> getSupportedProtocols() {
        return emptyList();
    }

    /**
     * Cipher suite TLS (per esempio {@code TLS_DHE_RSA_WITH_AES_256_GCM_SHA384}) che il connector propone al
     * server. Se la lista e' vuota si usano quelle di default di Apache HttpClient, che escludono le cipher
     * suite DHE e CBC perche' considerate deboli: un server vecchio che accetta solo quelle risponde con
     * {@code handshake_failure}. Si valorizza solo per i server che lo richiedono.
     *
     * @return {@link List} of {@link String}
     */
    default List<String> getSupportedCipherSuites() {
        return emptyList();
    }
}
