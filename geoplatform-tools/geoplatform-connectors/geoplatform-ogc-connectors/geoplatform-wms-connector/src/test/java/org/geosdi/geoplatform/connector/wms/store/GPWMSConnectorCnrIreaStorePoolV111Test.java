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
package org.geosdi.geoplatform.connector.wms.store;

import org.geosdi.geoplatform.connector.server.v111.GPWMSDescribeLayerV111Request;
import org.geosdi.geoplatform.connector.server.v111.GPWMSGetCapabilitiesV111Request;
import org.geosdi.geoplatform.connector.server.v111.IGPWMSConnectorStoreV111;
import org.geosdi.geoplatform.wms.v111.Layer;
import org.geosdi.geoplatform.wms.v111.LayerDescription;
import org.geosdi.geoplatform.wms.v111.WMSDescribeLayerResponse;
import org.geosdi.geoplatform.wms.v111.WMTMSCapabilities;
import org.junit.Before;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.InputSource;

import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.sax.SAXSource;
import java.io.InputStream;
import java.util.List;

import static java.lang.Boolean.FALSE;
import static java.lang.Class.forName;
import static java.util.Arrays.asList;
import static java.util.stream.Collectors.toList;
import static org.geosdi.geoplatform.connector.jaxb.repository.JAXBContextConnectorRepository.getProvider;
import static org.geosdi.geoplatform.connector.jaxb.repository.WMSConnectorJAXBContextV111.WMS_CONTEXT_KEY_V111;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.runners.MethodSorters.NAME_ASCENDING;
import static org.mockito.Mockito.*;

/**
 * Legge le risposte del GeoServer del CNR IREA salvate nelle risorse: i layer usati qui non sono più pubblicati.
 *
 * @author Giuseppe La Scaleia - CNR IMAA geoSDI Group
 * @email giuseppe.lascaleia@geosdi.org
 */
@FixMethodOrder(value = NAME_ASCENDING)
public class GPWMSConnectorCnrIreaStorePoolV111Test {

    private static final Logger logger = LoggerFactory.getLogger(GPWMSConnectorCnrIreaStorePoolV111Test.class);
    //
    private static final String DTSUP_LAYER = "dtsup_campania_20150324_20201122";
    private static final String DTSEW_LAYER = "dtsew_campania_20150324_20201122";
    //
    private IGPWMSConnectorStoreV111 wmsServerConnector;

    /**
     * Prepara il connettore simulato.
     */
    @Before
    public void setUp() {
        this.wmsServerConnector = mock(IGPWMSConnectorStoreV111.class);
    }

    /**
     * La GetCapabilities contiene i due layer degli spostamenti della Campania.
     *
     * @throws Exception se la risposta non si legge
     */
    @Test
    public void a_wmsGetCapabilitiesV111Test() throws Exception {
        // WMSGetCapabilitiesV111Request non è pubblica, quindi il mock si crea dal nome della classe.
        GPWMSGetCapabilitiesV111Request mockRequest = (GPWMSGetCapabilitiesV111Request) mock(forName("org.geosdi.geoplatform.connector.server.v111.WMSGetCapabilitiesV111Request"));
        doReturn(readResponse("/getcapabilitiesCnrIrea_1.1.1.xml")).when(mockRequest).getResponse();
        doReturn(mockRequest).when(this.wmsServerConnector).createGetCapabilitiesRequest();
        GPWMSGetCapabilitiesV111Request wmsGetCapabilitiesRequest = this.wmsServerConnector.createGetCapabilitiesRequest();
        WMTMSCapabilities response = (WMTMSCapabilities) wmsGetCapabilitiesRequest.getResponse();
        logger.debug("###############################WMS_GET_CAPABILITIES_V111_RESPONSE : {}\n", response);
        assertEquals("1.1.1", response.getVersion());
        List<String> layers = response.getCapability().getLayer().getLayer().stream()
                .map(Layer::getName)
                .collect(toList());
        assertTrue(layers.containsAll(asList("geonode:".concat(DTSUP_LAYER), "geonode:".concat(DTSEW_LAYER))));
        verify(this.wmsServerConnector).createGetCapabilitiesRequest();
    }

    /**
     * La DescribeLayer descrive i due layer richiesti, nello stesso ordine.
     *
     * @throws Exception se la risposta non si legge
     */
    @Test
    public void b_wmsDescribeLayerV11Test() throws Exception {
        GPWMSDescribeLayerV111Request mockRequest = mock(GPWMSDescribeLayerV111Request.class, RETURNS_SELF);
        doReturn(readResponse("/describeLayerCnrIrea-111.xml")).when(mockRequest).getResponse();
        doReturn(mockRequest).when(this.wmsServerConnector).createDescribeLayerRequest();
        GPWMSDescribeLayerV111Request wmsDescribeLayerRequest = this.wmsServerConnector.createDescribeLayerRequest();
        WMSDescribeLayerResponse response = wmsDescribeLayerRequest.withLayers(DTSUP_LAYER, DTSEW_LAYER).getResponse();
        logger.info("##########################WMS_DESCRIBE_LAYER_RESPONSE_V111 : {}\n", response);
        assertEquals(asList("geonode:".concat(DTSUP_LAYER), "geonode:".concat(DTSEW_LAYER)), response.getLayerDescription().stream()
                .map(LayerDescription::getName)
                .collect(toList()));
        verify(mockRequest).withLayers(DTSUP_LAYER, DTSEW_LAYER);
    }

    /**
     * @param theResource la risorsa con la risposta del server
     * @return la risposta letta con il contesto JAXB del connettore WMS 1.1.1
     * @throws Exception se la risorsa non c'è o non si legge
     */
    private static Object readResponse(String theResource) throws Exception {
        SAXParserFactory parserFactory = SAXParserFactory.newInstance();
        // Il DTD sta sul server del CNR IREA: senza questa riga il test aprirebbe una connessione.
        parserFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", FALSE);
        try (InputStream inputStream = GPWMSConnectorCnrIreaStorePoolV111Test.class.getResourceAsStream(theResource)) {
            assertNotNull("La risorsa " + theResource + " non deve essere null.", inputStream);
            return getProvider(WMS_CONTEXT_KEY_V111).acquireUnmarshaller()
                    .unmarshal(new SAXSource(parserFactory.newSAXParser().getXMLReader(), new InputSource(inputStream)));
        }
    }
}
