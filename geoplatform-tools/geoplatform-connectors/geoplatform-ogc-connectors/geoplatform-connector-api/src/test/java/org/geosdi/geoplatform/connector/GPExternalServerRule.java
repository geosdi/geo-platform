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
package org.geosdi.geoplatform.connector;

import org.junit.AssumptionViolatedException;
import org.junit.rules.TestRule;
import org.junit.runner.Description;
import org.junit.runners.model.Statement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nonnull;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import static com.google.common.base.Preconditions.checkArgument;
import static javax.annotation.meta.When.NEVER;

/**
 * Regola per i test su server esterni reali: se il server non si raggiunge (DNS, connessione, timeout) il test
 * risulta saltato invece che fallito. Gli altri errori (handshake TLS, status HTTP, lettura della risposta) possono
 * dipendere dal nostro codice e fanno fallire il test come prima.
 *
 * @author Giuseppe La Scaleia - CNR IMAA geoSDI Group
 * @email giuseppe.lascaleia@geosdi.org
 */
public class GPExternalServerRule implements TestRule {

    private static final Logger logger = LoggerFactory.getLogger(GPExternalServerRule.class);

    /**
     * @param theBase        il test da eseguire
     * @param theDescription la descrizione del test
     * @return {@link Statement} che salta il test se il server esterno non si raggiunge
     */
    @Override
    public Statement apply(@Nonnull(when = NEVER) Statement theBase, @Nonnull(when = NEVER) Description theDescription) {
        checkArgument(theBase != null, "Il parametro theBase non deve essere null.");
        checkArgument(theDescription != null, "Il parametro theDescription non deve essere null.");
        return new Statement() {

            /**
             * @throws Throwable l'errore del test, se non dipende dalla raggiungibilità del server
             */
            @Override
            public void evaluate() throws Throwable {
                try {
                    theBase.evaluate();
                } catch (Throwable ex) {
                    Throwable networkError = findNetworkError(ex);
                    if (networkError == null) {
                        throw ex;
                    }
                    logger.warn("Test {} saltato, server esterno non raggiungibile: {}", theDescription.getDisplayName(),
                            networkError.toString());
                    throw new AssumptionViolatedException("Server esterno non raggiungibile: " + networkError, ex);
                }
            }
        };
    }

    /**
     * @param theError l'errore del test
     * @return la causa di rete, null se l'errore non dipende dalla raggiungibilità del server
     */
    static Throwable findNetworkError(Throwable theError) {
        for (Throwable cause = theError; cause != null; cause = cause.getCause()) {
            if (isNetworkError(cause)) {
                return cause;
            }
        }
        return null;
    }

    /**
     * @param theError l'errore da controllare
     * @return true se il server non si raggiunge o non risponde in tempo
     */
    private static boolean isNetworkError(Throwable theError) {
        // "Network is unreachable" arriva come SocketException semplice, la stessa classe di "Connection reset", che
        // invece può dipendere da noi (per esempio dal TLS) e non va nascosta.
        return (theError instanceof UnknownHostException) || (theError instanceof ConnectException)
                || (theError instanceof NoRouteToHostException) || (theError instanceof SocketTimeoutException)
                || ((theError instanceof SocketException) && (theError.getMessage() != null)
                && (theError.getMessage().contains("unreachable")));
    }
}
