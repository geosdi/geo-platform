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
import org.junit.Test;
import org.junit.runner.Description;
import org.junit.runners.model.Statement;

import javax.net.ssl.SSLHandshakeException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

/**
 * Controlla quali errori fanno saltare un test su un server esterno e quali lo fanno fallire.
 *
 * @author Giuseppe La Scaleia - CNR IMAA geoSDI Group
 * @email giuseppe.lascaleia@geosdi.org
 */
public class GPExternalServerRuleTest {

    /**
     * Gli errori di rete, anche annidati in altre eccezioni, fanno saltare il test.
     *
     * @throws Throwable se la regola lascia passare l'errore
     */
    @Test
    public void networkErrorsSkipTheTest() throws Throwable {
        for (Throwable error : new Throwable[]{new UnknownHostException("host"), new ConnectException("refused"),
                new SocketTimeoutException("Read timed out"), new SocketException("Network is unreachable"),
                new IllegalStateException(new IOException(new SocketTimeoutException("Read timed out")))}) {
            try {
                evaluate(error);
            } catch (AssumptionViolatedException ex) {
                assertSame(error, ex.getCause());
                continue;
            }
            fail("Il test doveva risultare saltato per " + error);
        }
    }

    /**
     * Gli errori che possono dipendere dal nostro codice arrivano invariati.
     */
    @Test
    public void otherErrorsFailTheTest() {
        for (Throwable error : new Throwable[]{new SSLHandshakeException("handshake_failure"),
                new SocketException("Connection reset"), new SocketException(), new IllegalStateException("HTTP 500"),
                new AssertionError("valore sbagliato")}) {
            try {
                evaluate(error);
            } catch (Throwable ex) {
                assertSame(error, ex);
                continue;
            }
            fail("Il test doveva fallire per " + error);
        }
    }

    /**
     * Un test che riesce resta riuscito.
     *
     * @throws Throwable se la regola segnala un errore
     */
    @Test
    public void successIsUnchanged() throws Throwable {
        evaluate(null);
    }

    /**
     * @param theError l'errore del test simulato, null se il test riesce
     * @throws Throwable l'errore che esce dalla regola
     */
    private static void evaluate(Throwable theError) throws Throwable {
        new GPExternalServerRule().apply(new Statement() {

            /**
             * @throws Throwable l'errore simulato
             */
            @Override
            public void evaluate() throws Throwable {
                if (theError != null) {
                    throw theError;
                }
            }
        }, Description.createTestDescription(GPExternalServerRuleTest.class, "test")).evaluate();
    }
}
