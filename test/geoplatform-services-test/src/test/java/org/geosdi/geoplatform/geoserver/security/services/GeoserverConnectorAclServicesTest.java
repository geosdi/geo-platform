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
package org.geosdi.geoplatform.geoserver.security.services;

import org.geosdi.geoplatform.connector.geoserver.model.security.rule.GPGeoserverRule;
import org.geosdi.geoplatform.connector.geoserver.model.security.rule.GPGeoserverRules;
import org.geosdi.geoplatform.connector.geoserver.model.security.rule.GeoserverRule;
import org.geosdi.geoplatform.geoserver.GeoserverConnectorTest;
import org.junit.After;
import org.junit.Before;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Stream.of;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.runners.MethodSorters.NAME_ASCENDING;

/**
 * @author Vito Salvia - CNR IMAA geoSDI Group
 * @email vito.salvia@gmail.com
 */
@FixMethodOrder(NAME_ASCENDING)
public class GeoserverConnectorAclServicesTest extends GeoserverConnectorTest {

    static final Logger logger = LoggerFactory.getLogger(GeoserverConnectorAclServicesTest.class);
    // rules on a service that does not exist, used only by this test: the ones on a real service can belong to someone else.
    private static final String ALL_METHODS_RULE = "gp_acl_test.*";
    private static final String CAPABILITIES_RULE = "gp_acl_test.GetCapabilities";

    /**
     * An interrupted run can leave the rules on the server, and GeoServer refuses to create them again.
     *
     * @throws Exception
     */
    @Before
    public void deleteRulesBeforeTest() throws Exception {
        this.deleteTestRules();
    }

    /**
     * @throws Exception
     */
    @After
    public void deleteRulesAfterTest() throws Exception {
        this.deleteTestRules();
    }

    @Test
    public void a_loadAclServices() throws Exception {
        logger.info("################### {}\n", this.geoserverConnectorStore.loadAclServices().getResponse());
    }

    @Test
    public void b_createAclServices() throws Exception {
        this.createTestRules();
    }

    @Test
    public void c_updateAclServices() throws Exception {
        this.createTestRules();
        logger.info("################### {}\n",
                this.geoserverConnectorStore.updateAclServices().withBody(this.toTestRules("ROLE_ANONYMOUS")).getResponseAsString());
        this.assertTestRules("ROLE_ANONYMOUS");
    }

    @Test
    public void d_deleteAclServices() throws Exception {
        this.createTestRules();
        this.deleteTestRules();
    }

    /**
     * @throws Exception
     */
    private void createTestRules() throws Exception {
        logger.info("################### {}\n",
                this.geoserverConnectorStore.createAclServices().withBody(this.toTestRules("*")).getResponse());
        this.assertTestRules("*");
    }

    /**
     * @throws Exception
     */
    private void deleteTestRules() throws Exception {
        for (String resource : List.of(ALL_METHODS_RULE, CAPABILITIES_RULE)) {
            if (this.loadRules().containsKey(resource)) {
                logger.info("################### {}\n",
                        this.geoserverConnectorStore.deleteAclServicesByRule().withResource(resource).getResponse());
                assertFalse("The Rule " + resource + " must be deleted.", this.loadRules().containsKey(resource));
            }
        }
    }

    /**
     * @param value
     * @throws Exception
     */
    private void assertTestRules(String value) throws Exception {
        Map<String, String> rules = this.loadRules();
        assertEquals("Value of the Rule " + ALL_METHODS_RULE, value, rules.get(ALL_METHODS_RULE));
        assertEquals("Value of the Rule " + CAPABILITIES_RULE, value, rules.get(CAPABILITIES_RULE));
    }

    /**
     * @return the values of the rules on the server, by resource.
     * @throws Exception
     */
    private Map<String, String> loadRules() throws Exception {
        return this.geoserverConnectorStore.loadAclServices().getResponse().getRules().stream()
                .collect(toMap(GeoserverRule::getResource, GeoserverRule::getValue));
    }

    /**
     * @param value
     * @return {@link GPGeoserverRules}
     */
    private GPGeoserverRules toTestRules(String value) {
        GPGeoserverRules rules = new GPGeoserverRules();
        rules.setRules(of(ALL_METHODS_RULE, CAPABILITIES_RULE).map(resource -> {
            GeoserverRule rule = new GPGeoserverRule();
            rule.setResource(resource);
            rule.setValue(value);
            return rule;
        }).collect(toList()));
        return rules;
    }
}
