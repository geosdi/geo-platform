# geo-platform

Framework webgis multi-modulo Maven (Java 21). Le versioni delle dipendenze stanno nel progetto
`geoplatform-dependencies` (in `../geoplatform-dependencies`), importato come BOM.

## Remote

- `upstream`: `geosdi/geo-platform`, il progetto del gruppo.
- `origin`: il fork personale.

I push vanno fatti su tutti e due i remote, `origin` e `upstream`, per `main` e per `2.0.x`.

## Rami

- `main`: il ramo principale, `2.1-SNAPSHOT` (fino al 2026-12-27 si chiamava `spring-upgrade`).
- `2.0.x`: la linea `2.0.2-SNAPSHOT` (il vecchio `master`).

## Ripartenza

A inizio sessione leggere `docs/ripartenza.md`, se c'è: è il punto da cui riprendere (resta sul singolo Mac, non va in
git).

## Commit

- Nei messaggi di commit e nelle descrizioni delle PR non citare mai Claude: niente riga
  `Co-Authored-By: Claude ...` né "Generated with Claude Code".
- Promemoria e lavori da riprendere si scrivono in questo file, nei "Lavori aperti", e poi si fanno commit e push: la
  memoria di Claude Code resta sul singolo Mac e su un altro non c'è.

## Build e test

- Alcuni moduli (per esempio `geoplatform-wfs-connector`) dipendono da `org.geosdi:csv-api-support`, che sta in
  `../gp_advanced_extensions`: Maven lo scarica da `geosdi-snapshots` su `repo.geosdi.org` (verificato il 2026-12-27
  con un repository locale vuoto). Per provare una modifica non ancora pubblicata va installato da quel progetto.
- Il workflow `build` di GitHub, sulle pull request, compila tutto, test compresi, senza eseguirli; i test completi e il
  deploy restano a Jenkins.
- Il `pom.xml` padre forza `<skipTests>false</skipTests>` nel surefire: per non lanciare i test serve
  `-Dmaven.test.skip=true`, `-DskipTests` non basta. Con `-Dmaven.test.skip=true` però i test-jar installati restano
  senza classi: se un test non compila per una classe che sta in `src/test` di un altro modulo (per esempio
  `GPConnectorFile` di `geoplatform-connector-api`), reinstallare quel modulo con i test.
- JDK per ramo: `main` si compila e si prova con il 21, `2.0.x` con l'11. Con il 21 su `2.0.x` falliscono 3 test di
  `WSAccountTest` (`IllegalParameterFault.getMessage()` è `null`), con l'11 passano (2026-12-28).
- Sempre `mvn clean` nei comandi, e di nuovo `mvn clean` alla fine di compilazioni e test.
- Non mandare l'output completo di Maven su file: i test di `geoplatform-wms-connector` scrivono molto log e Maven
  rallenta da 30 secondi a 9 minuti. Filtrare con `grep` (Tests run, Reactor Summary, BUILD, Total time).
- Lanciare i test con `-Dsurefire.timeout=300`, così un test bloccato non ferma il build.
- I test WFS sul nostro GeoServer (150.145.141.92, in `WFSGetFeaturesRequestTest`) restano reali, non mock. Quelli sui
  layer della Protezione Civile leggono risposte salvate nelle risorse, con Mockito (deciso il 2027-01-01): il server
  risponde a tratti e il test delle grandi dighe aveva le credenziali nel codice. Niente credenziali nei test.
- I test verso server esterni usano `GPExternalServerRule` (test-jar di `geoplatform-connector-api`): se il server non si
  raggiunge il test risulta saltato, gli altri errori lo fanno fallire. I server spenti hanno `@Ignore("Server is Down")`.
- `geoplatform-services-test` passa tutto (2026-12-28: 315 test, 41 saltati), ma dipende da server esterni (GeoServer,
  WFS). Il connettore lancia un'eccezione per ogni status fuori dai 2xx, quindi una risorsa rimasta sul server fa
  fallire la creazione dopo: i test di stili, namespace e ACL usano nomi fissi, solo loro, e li cancellano prima e dopo ogni test. Il workspace
  `ws_vito` non va cancellato: contiene datastore e layer (`layer_importer148` serve a
  `GPWMSConnectorStoreV111InternalTest`).

## Binding JAXB

- I binding di `geoplatform-xml-binding` e tutto geo-platform usano `jakarta.xml.bind` (JAXB 4); JAXB javax non c'è più.
- Le classi dei binding stanno in `src/main/java` e in alcune ci sono modifiche fatte a mano. Configurazione, dove stanno
  le modifiche e procedura di rigenerazione: `geoplatform-xml-binding/RIGENERAZIONE-BINDING.md`. Prima di rigenerare,
  generare a parte, fare il diff e rivedere con chi mantiene i binding le modifiche da portare nei `.xjb`.

## Lavori aperti

- Dopo il 2027-01-27, quando tutti hanno allineato i cloni, togliere l'avviso sulla rinomina dei rami dai README di
  geo-platform, `geoplatform-dependencies` e `gp_advanced_extensions`, e questa voce.

In ordine di priorità (deciso il 2026-11-03):

1. Passare alla release di domino-jackson che contiene la correzione per `@JsonTypeInfo`/`@JsonSubTypes` sui supertipi.
   **Correzione in `development` di DominoKit, release non ancora uscita** (2026-12-27: l'ultima è la 1.0.6; si prevede
   a breve).
   - La nostra PR [#102](https://github.com/DominoKit/domino-jackson/pull/102) è stata chiusa senza unirla il
     2026-12-21: la sostituisce il commit combinato
     [c4bf2d2](https://github.com/DominoKit/domino-jackson/commit/c4bf2d21e3934e5a341f0858c2c295394d4beadb) su
     `development` (classi e interfacce, filtro dei sottotipi assegnabili, test). Chiusa anche l'issue
     [#101](https://github.com/DominoKit/domino-jackson/issues/101). Non c'è più una revisione da seguire.
   - All'uscita della release: aggiornare `domino-jackson`/`domino-jackson-processor` nel BOM
     `geoplatform-gwt-dependency` (pom e `build.gradle`) e rifare la prova
     `prove/domino-rest-count-layer-features` del ramo `domino-rest` di `gp_advanced_extensions`. Il fork in
     `../domino-jackson` non serve più.
   - Cambia un comportamento rispetto alla 1.0.6: un campo dichiarato con un sottotipo di una classe annotata (in
     `InheritanceWithJsonTypeInfoTest`, `genericField`) scrive `"@type"`, come fa Jackson.
   - Il mapper che il server usa davvero è `getConfiguredMapper()` di `CXFJacksonProvider` (introspector Jackson più
     JAXB); `getDefaultMapper()` ha solo l'introspector JAXB e ignora `@JsonTypeInfo`, quindi non va usato nelle
     verifiche.
2. Sostituire RestyGWT con Domino REST. **Migrazione fatta il 2026-11-04 sui rami `domino-rest`** di
   `geoplatform-dependencies`, geo-platform e `gp_advanced_extensions` (pubblicati su `origin`, non ancora uniti a
   `main`): Domino REST è mantenuto, usa `jakarta.ws.rs` e funziona con GWT 2, mentre RestyGWT 2.2.7 (maggio
   2020) legge solo `javax.ws.rs` e `javax.xml.bind`.
   - BOM `geoplatform-gwt-dependency` (pom e `build.gradle`): `domino-rest-client`/`domino-rest-processor` 2.0.2,
     `domino-jackson`/`domino-jackson-processor` 1.0.6, `elemental2` (`core`, `dom`, `promise`) 1.3.2. GWT resta
     2.13.1, che è l'ultima. gwt-jackson tolto; RestyGWT è ancora nel BOM (lo usa la prova
     per il confronto).
   - Client migrati: `LayerBuilderService` (`layer-builder-gwt`), `FileImporterService`, `CSVImporterService`,
     `WFSGeocodingService` (`gp-wfst-widget`): interfacce `jakarta.ws.rs` con `@RequestFactory(serviceRoot =
     "http://localhost:8080/geoplatform-service")`, stessi URL di prima; i delegate usano la factory generata
     (`...ServiceFactory.INSTANCE.metodo(...).onSuccess(...).onFailed(...).send()`) e chiamano
     `DominoRestConfig.initDefaults()` in un blocco statico; dove il chiamante passava un `MethodCallback` ora passa
     `Success` e `Fail`. I messaggi d'errore (`{"gpRestExceptionMessage":{"message":...}}`) si leggono con
     `GPRestErrorMessage` di `basic-widget`. Tolti perché senza chiamanti: `createLayer` (il layer si crea con il
     command dispatcher), `findJobExecution` del CSV importer e il mapper gwt-jackson di `LayerUpdateFeatureRequest`.
     Il secondo `searchAddress` del layer builder è diventato `searchAddressByLonLat` (Domino genera una classe per
     nome di metodo). `geofence-gwt` aveva RestyGWT e `GwtJackson` solo nel pom e nel `.gwt.xml`: tolti.
   - I sorgenti generati dai processor di Domino vanno nel jar, perché il compilatore GWT dell'applicazione legge i
     sorgenti da lì: `maven-resources-plugin` (`copy-generated-gwt-sources`, fase `process-classes`) li copia in
     `target/classes`. In `gp_advanced_extensions` l'esecuzione sta nel `pluginManagement` di `gp-advanced-widget`,
     spenta per default (il plugin gira in tutti i moduli), e i moduli client la accendono con
     `copy-generated-gwt-sources.skip=false`; in geo-platform sta nel pom di `gp-wfst-widget`.
   - DTO corretti, errori che c'erano già con RestyGWT: `setFid()` in `JDBCTableNameQueryParam` (domino-jackson non usa i
     campi privati senza setter); `@JsonProperty("jDBCTemplateQueryUpdateParam")` in `LayerUpdateFeatureRequestGWT` (il
     server ignorava la proprietà e l'aggiornamento falliva la validazione); `@JsonValue` su `name()` in
     `JDBCColumnSchemaDataType` (Jackson 3 scrive gli enum con `toString()` per default, domino-jackson li legge per
     nome); DTO del geocoding tipizzati (`FeatureDTO` con `FeaturePointDTO` e `FeaturePropertiesDTO` al posto di
     `JSONValue` e `Map<String, Object>`, con `ignoreUnknown`).
   - Le risposte degli upload, che le servlet della base app girano al browser così come le scrive il servizio, si
     leggono con domino-jackson in DTO del client e poi si convertono nei tipi di prima, perché domino-jackson non
     legge `Map<String, Object>`, `Object` né campi dichiarati come interfaccia senza `@JsonTypeInfo` (ignora
     `@JsonDeserialize`): `FileImporterLayerResponse` per il `GPCreateLayerBuilderResponse` del file importer (la mappa
     `layerProperties` si ricostruisce con `toLayerPropertiesMap()`), `CSVSchemaResponse` per il `GPCSVSchema`
     dell'upload e della ricarica del CSV importer (`toSchema()`, valori delle celle come stringhe). gwt-jackson non è
     più usato.
   - Verifiche: la prova `prove/domino-rest-count-layer-features` del ramo `domino-rest` di `gp_advanced_extensions`
     (README con prerequisiti) copre tutti i metodi dei quattro servizi, richieste lette dal mapper del server e
     risposte scritte dal server lette da domino-jackson, sulla JVM e in GWT `-prod` (14 + 11 test verdi); la
     compilazione GWT completa della base app (`mvn clean compile gwt:compile`, il goal `compile` nel pom è commentato)
     riesce. Ignorava 18 file già rotti e non usati; 15 erano di un vecchio `com.google.gwt:gwt-user` 2.0.3, portato da
     `gwt-ajaxloader` (via `gwt-maps-api` di `streetview`), finito anche nel `WEB-INF/lib` del war: escluso nel pom di
     `streetview` (ramo `domino-rest` di `gp_advanced_extensions`), ora le unità ignorate sono 2.
   - Finché domino-jackson non rilascia la correzione del punto 1, `countLayerFeatures` e `loadLayerSchema` mandano
     `JDBCTableNameQueryParam` senza `"type"` e il server risponde `InvalidTypeIdException`. `-Ddomino-jackson.version`
     da riga di comando non cambia la versione del BOM importato: per provare il fork in un modulo del progetto va
     cambiata la versione nel BOM.
   - Lo stesso DTO ha il suo mapper generato in più moduli (stesso nome e package, per esempio quello di
     `GPLayerBuilderWorkSpacesResponse`): con la stessa versione di domino-jackson sono identici, ma si potrebbero
     generare una volta sola nel modulo dei DTO.
   - Da fare: provare dalla UI (punti 3 e 4); unire i rami `domino-rest` a `main` (chiedere prima a
     Peppino) e togliere RestyGWT dal BOM; spostare la service root `localhost:8080` in una configurazione (serve per
     Docker, punto 3).
3. Dockerizzare il frontend (`geoplatform-base-app`) e il backend, per avviare davvero l'applicazione. **Backend fatto
   il 2026-11-04**: cartella `docker/` del ramo `docker` di `geoplatform-base-app` (pubblicato su `origin`), con
   README. `geoplatform-service.war` (tutti i profili, `-Dfull`) su Tomcat 11 (Spring 7 vuole Jakarta EE 11), PostGIS
   (database `gp`, `jdbc_template` con le tabelle di Spring Batch, `preview_gp`), GeoServer 2.28.4 (la `V28x` di
   `GeoserverVersion`) con l'estensione Importer e la risorsa JNDI `jdbc/postgres_layerbuilder`, Mailpit per le mail.
   La configurazione sta in `GP_DATA_DIR` (system property, come le altre `GP_*`). I dati del core li carica
   `BootstrapInitializerTest` di `geoplatform-initializer` (`bootstrap-core.sh`, cancella e ricrea il core):
   `insert.sql` di `geoplatform-dao` non corrisponde più al modello. Provati da `curl`: servizi CXF, geocoding
   (Nominatim vero), CORS, `loadWorkspaces`, `createWorkspace`, `countLayerFeatures` e `loadLayerSchema` (con
   `"type"`). Al primo avvio sono saltati fuori tre errori, corretti nei rami `domino-rest`: ehcache 3.4.0 javax di
   `gt-geotiff` nel war, FreeMarker 2.3.34 di `hibernate-reveng` (versione ora nel BOM `geoplatform-spring-dependency`),
   NPE di `loadWorkspaces` con GeoServer senza workspace. **Frontend fatto il 2026-11-04**: container `baseapp`
   (`baseapp.war` nella radice di Tomcat 11, http://localhost:9393/BaseApp.html, account `admin`/`admin`), costruito da
   `build-frontend.sh`, configurazione in `frontend/conf/gp-ws.properties`; in `web.xml` la configurazione della stampa
   ora è relativa (`WEB-INF/config.yaml`) invece del percorso assoluto di un Mac. Il browser chiama i servizi Domino su
   `localhost:8080` (CORS). Da fare: la service root in una configurazione e nginx davanti (stessa origine); gli
   indirizzi di GeoServer (`http://geoserver:8080` dentro compose, che il browser non risolve); il datastore JNDI del layer builder si crea solo alla creazione del layer, da provare dalla UI;
   un `logback.xml` meno verboso per il container (oggi alcuni logger scrivono chiavi e password). Dettagli e decisioni
   sulla modalità sviluppo nel `CLAUDE.md` di `../gp_advanced_extensions` ("`mvn gwt:run` della base app").
4. Con l'applicazione avviata, verificare dal client le chiamate REST migrate a Domino (layer builder, workspace del
   file e del CSV importer, geocoding WFS). **Prova dalla UI iniziata il 2026-11-04**: stato, correzioni fatte e
   lavori rimasti, in ordine, nei "Lavori aperti" di `../geoplatform-base-app/CLAUDE.md` (ramo `docker`). Quello è il
   riferimento per i punti 3 e 4.
5. ~~Gli 8 test di `geoplatform-services-test` sui server esterni~~: risolto il 2026-12-28 (stili e namespace
   cancellati prima e dopo ogni test; quelli WFS passano di nuovo senza modifiche).
6. `geoplatform-geoserver-rest`: nelle request PUT/DELETE il successo viene dedotto dal body vuoto; va deciso dallo
   status HTTP.
7. `httpcore5` 5.5 non è allineato a `httpclient5` 5.6.5. **Trovato il 2026-12-05, deciso di lasciare così su
   `main`.** `GPWMSConnectorStoreToscanaV111Test.a_wmsGetCapabilitiesV111Test` falliva con
   `SSLHandshakeException: handshake_failure` (anche su Jenkins, JDK 21).
   - Causa: `mappe.regione.toscana.it` accetta solo TLS 1.2 con `TLS_DHE_RSA_WITH_AES_256_GCM_SHA384` (DH a 1024 bit,
     niente ECDHE né TLS 1.3). Il core 5.5 (aggiornato il 2026-11-24, commit `4730088` di `geoplatform-dependencies`)
     ha irrigidito `TlsCiphers.isWeak`: scarta le suite `TLS_DHE_*`, `TLS_ECDH_*`, `TLS_RSA_*` e le CBC, e il
     ClientHello passa da tutte le suite del JDK a 9 (TLS 1.3 ed ECDHE con GCM o ChaCha20). `httpclient5` 5.6.5 è
     costruito con il core 5.4.4 (`httpcore.version` del suo parent). Con il core 5.4.4 la connessione riesce, con il
     5.5 no, a parità di client e di JDK (21); non dipende dal JDK. Provato con il client di Apache da solo, non
     dentro il progetto (il build offline non risolve più `mockito-core` 5.25.0 dopo il commit "Upgrade Mockito
     Version"): serve un build online.
   - Anche `httpclient5` 5.7-beta1 con core 5.5 o 5.5-beta4 fallisce: aggiornare il client non risolve, il filtro è
     voluto dal core. La 5.7 finale non è provata.
   - Fatto: `GPPooledConnectorConfig` ha `getSupportedProtocols()` e `getSupportedCipherSuites()`, dal builder con
     `withSupportedProtocols(...)` e `withSupportedCipherSuites(...)`; se vuoti non cambia nulla. Passano a
     `DefaultClientTlsStrategy` e le suite indicate non vengono filtrate. Il test Toscana le usa (ECDHE e DHE, GCM) e
     ha `withInsecureTls(false)`: passa su JDK 21, 25 e 27.
   - `2.0.x` non ha il problema (core 5.4.4, il test Toscana passa su JDK 21 senza modifiche; JDK 27 non compila
     nemmeno i moduli a monte): nessun cherry-pick necessario. Il ramo `main` ha il core 5.5 e i
     campi insieme.
   - Da decidere: riportare il core a 5.4.4 nel BOM `geoplatform-httpclient-dependency` (coppia supportata dal
     client) e far aggiornare a Renovate client e core nello stesso gruppo, oppure tenere il 5.5. Con il 5.5 ogni
     altro server vecchio che accetta solo DHE o CBC va configurato con `withSupportedCipherSuites`.
   - `insecureTls` vale `TRUE` per default (trust-all): con `TRUE` il nome host viene comunque controllato (provato su
     `expired.badssl.com`), la catena no. Il default andrebbe portato a `FALSE`, dopo aver cercato chi si appoggia a
     quello attuale.
   - Test `stax` e `stax2` di `geoplatform-wms-connector`: i dump delle feature collection (oltre 300 MB a ogni
     lancio, console bloccata) sono ora `logger.debug`, e i due logger di `logback-test.xml` stanno a `info`; per
     vederli portarli a `debug`. In 267 righe la lettura del file avviene dentro la chiamata di log
     (`...writeValueAsString(reader.read(...))`): non avvolgerle in `isDebugEnabled()`, il test non leggerebbe più il
     file. Misure (logger a `warn`): gruppo `stax`/`stax2` 34 s per 542 test, `GPWMSFeatureStoreTest` 7 s con
     Maven, `GPWMSFeatureStoreTheoriesTest` 4 s (91 file, 11,5 MB): è il lavoro del reader, non dei test.
