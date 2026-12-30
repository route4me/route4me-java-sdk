package com.route4me.sdk.services.telematics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.testsupport.Fixtures;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link TelematicsManager}: telematics registration, connections and vendors.
 *
 * <p>The deprecated vendor methods of the retired {@code telematics.route4me.com} host throw
 * without sending a request, so the API key never reaches that host.
 */
public class TelematicsManagerTest {

    private static final String API = "api.route4me.com";
    private static final String WH = "wh.route4me.com";
    private static final String CONNECTIONS_EP = "/api.v4/telematics/connections.php";
    /** A made-up telematics API token, not the account API key. */
    private static final String TOKEN = "TELEMATICS-TOKEN";

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private TelematicsManager manager() {
        return http.install(new TelematicsManager(MockHttp.API_KEY));
    }

    /** Builds a sample telematics connection with fake vendor credentials and no vendor API key. */
    private static TelematicsConnection credentials() {
        TelematicsConnection credentials = new TelematicsConnection();
        credentials.setName("Example connection");
        credentials.setVendor("example-fleet");
        credentials.setVendorID(55);
        credentials.setAccountID("ACCOUNT-1");
        credentials.setUsername("fleet-user");
        credentials.setPassword("vendor-password");
        credentials.setIsEnabled(1);
        return credentials;
    }

    /** Builds a sample telematics connection with a fake vendor API key. */
    private static TelematicsConnection credentialsWithVendorKey() {
        TelematicsConnection credentials = credentials();
        credentials.setApiKey("VENDOR-KEY");
        return credentials;
    }

    /** Builds sample metadata, with a key whose value is {@code null}. */
    private static Map<String, Object> metadata() {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("depot", "North");
        metadata.put("old_key", null);
        return metadata;
    }

    // ------------------------------------------------------------------ registration and connections

    @Test
    public void registerMemberSendsTheMemberId() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'api_token':'TELEMATICS-TOKEN','id':'REG-1','created_at':'2026-10-21'}"));

        TelematicsMemberRegister registration = manager.registerMember(1001);

        http.request().assertEndpoint("GET", API, "/api.v4/telematics/register.php").assertQuery("member_id", "1001")
                .assertApiKeyInQuery();
        assertEquals(TOKEN, registration.getApiToken());
        assertEquals("REG-1", registration.getTelematicRegisterID());
    }

    @Test
    public void getTelematicsConnectionsSendsTheToken() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, "[" + Fixtures.read("telematics_connection.json") + "]");

        List<TelematicsConnection> connections = manager.getTelematicsConnections(TOKEN);

        http.request().assertEndpoint("GET", API, CONNECTIONS_EP).assertQuery("api_token", TOKEN);
        assertEquals(1, connections.size());
    }

    @Test
    public void getTelematicsConnectionsReturnsConnections() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, "[" + Fixtures.read("telematics_connection.json") + "]");

        List<TelematicsConnection> connections = manager.getTelematicsConnections(TOKEN);

        Object first = connections.get(0);
        assertTrue("got " + first.getClass().getName(), first instanceof TelematicsConnection);
        assertEquals("CONNECTION-1", connections.get(0).getConnectionToken());
    }

    @Test
    public void createTelematicsConnectionPostsTheCredentialsAsAForm() throws Exception {
        TelematicsManager manager = manager();
        http.respondWithFixture(200, "telematics_connection.json");

        TelematicsConnection created = manager.createTelematicsConnection(TOKEN, credentials());

        http.request().assertEndpoint("POST", API, CONNECTIONS_EP).assertQuery("api_token", TOKEN)
                .assertContentType("application/x-www-form-urlencoded")
                .assertForm("name", "Example connection")
                .assertForm("vendor", "example-fleet")
                .assertForm("vendor_id", "55")
                .assertForm("account_id", "ACCOUNT-1")
                .assertForm("username", "fleet-user")
                .assertForm("is_enabled", "1");
        assertEquals("CONNECTION-1", created.getConnectionToken());
        assertEquals(Integer.valueOf(3), created.getSyncedVehiclesCount());
    }

    @Test
    public void v4ConnectionRequestsCarryApiKeyOnlyOnceAsTheRouteMeKey() throws Exception {
        TelematicsManager manager = manager();
        http.respondToAll(200, Fixtures.read("telematics_connection.json"));

        manager.createTelematicsConnection(TOKEN, credentials());
        manager.updateTelematicsConnection(TOKEN, "CONNECTION-1", credentials());

        for (int i = 0; i < 2; i++) {
            http.request(i).assertApiKeyInQuery().assertForm("api_key", null);
        }
    }

    @Test
    public void v4ConnectionRequestsRefuseAVendorApiKey() {
        final TelematicsManager manager = manager();

        IllegalArgumentException created = http.expectThrows(IllegalArgumentException.class,
                () -> manager.createTelematicsConnection(TOKEN, credentialsWithVendorKey()));
        IllegalArgumentException updated = http.expectThrows(IllegalArgumentException.class,
                () -> manager.updateTelematicsConnection(TOKEN, "CONNECTION-1", credentialsWithVendorKey()));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createTelematicsConnection(TOKEN, null));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.updateTelematicsConnection(TOKEN, "CONNECTION-1", null));

        http.assertNoRequests();
        assertEquals(TelematicsManager.VENDOR_KEY_ON_V4_MESSAGE, created.getMessage());
        assertEquals(TelematicsManager.VENDOR_KEY_ON_V4_MESSAGE, updated.getMessage());
        assertTrue(created.getMessage().contains("createTelematicsConnectionV5"));
    }

    @Test
    public void v4ConnectionRequestsSendTheMetadataAsJsonText() throws Exception {
        TelematicsManager manager = manager();
        http.respondToAll(200, Fixtures.read("telematics_connection.json"));
        TelematicsConnection withMetadata = credentials();
        withMetadata.setMetadata(metadata());

        manager.createTelematicsConnection(TOKEN, withMetadata);
        manager.updateTelematicsConnection(TOKEN, "CONNECTION-1", withMetadata);
        manager.createTelematicsConnection(TOKEN, credentials());

        http.request(0).assertForm("metadata", "{\"depot\":\"North\",\"old_key\":null}");
        http.request(1).assertForm("metadata", "{\"depot\":\"North\",\"old_key\":null}");
        http.request(2).assertForm("metadata", null);
    }

    // ------------------------------------------------------------------ V5 connections

    @Test
    public void getTelematicsConnectionsV5ReadsAnEmptyArray() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, "[]");

        TelematicsConnectionV5[] connections = manager.getTelematicsConnectionsV5();

        assertEquals(0, connections.length);
        assertTrue(http.request().assertEndpoint("GET", WH, "/modules/api/v5.0/telematics/connections")
                .assertApiKeyAsBearer().assertNoBody().getQueryParameters().isEmpty());
    }

    @Test
    public void getTelematicsConnectionsV5ReadsEnabledConnectionsWithoutPagination() throws Exception {
        TelematicsManager manager = manager();
        String connectionToken = "example token+/=";
        http.respond(200, json("[{'id':9007199254740993,'user_id':4294967297,'root_member_id':4294967298,"
                + "'vendor_id':4294967299,'name':'North depot','connection_token':'example token+/=',"
                + "'is_enabled':true,'enable_vehicles_sync':true,'enable_addresses_sync':false,"
                + "'synced_addresses_count':5,'connection_status':false,'connection_message':'Check credentials',"
                + "'connection_state':4,'connection_state_label':'deactivated_credentials',"
                + "'metadata':{'asset_id':9007199254740993},'created_at':'2026-01-01T00:00:00Z',"
                + "'sync_entities':[{'id':'vehicles','alias':'fleet','title':'Vehicles','default_value':true,"
                + "'total_items':4,'synced_items':3,'last_sync_timestamp':'2026-02-01T00:00:00Z',"
                + "'created_timestamp':'2026-01-02T00:00:00Z'}]},"
                + "{'id':42,'is_enabled':true,'root_member_id':null}]"));

        TelematicsConnectionV5[] connections = manager.getTelematicsConnectionsV5();

        assertTrue(http.request().assertEndpoint("GET", WH, "/modules/api/v5.0/telematics/connections")
                .assertApiKeyAsBearer().assertNoBody().getQueryParameters().isEmpty());
        assertEquals(2, connections.length);
        TelematicsConnectionV5 first = connections[0];
        assertEquals(Long.valueOf(9007199254740993L), first.getId());
        assertEquals(Long.valueOf(4294967297L), first.getUserId());
        assertEquals(Long.valueOf(4294967298L), first.getRootMemberId());
        assertEquals(Long.valueOf(4294967299L), first.getVendorId());
        assertEquals("North depot", first.getName());
        assertEquals(connectionToken, first.getConnectionToken());
        assertEquals(Boolean.TRUE, first.getIsEnabled());
        assertEquals(Boolean.TRUE, first.getEnableVehiclesSync());
        assertEquals(Boolean.FALSE, first.getEnableAddressesSync());
        assertEquals(Integer.valueOf(5), first.getSyncedAddressesCount());
        assertEquals(Boolean.FALSE, first.getConnectionStatus());
        assertEquals("Check credentials", first.getConnectionMessage());
        assertEquals(Integer.valueOf(4), first.getConnectionState());
        assertEquals("deactivated_credentials", first.getConnectionStateLabel());
        assertEquals(Long.valueOf(9007199254740993L), first.getMetadata().get("asset_id"));
        assertEquals("2026-01-01T00:00:00Z", first.getCreatedAt());
        TelematicsConnectionV5.SyncEntity entity = first.getSyncEntities().get(0);
        assertEquals("vehicles", entity.getId());
        assertEquals("fleet", entity.getAlias());
        assertEquals("Vehicles", entity.getTitle());
        assertEquals(Boolean.TRUE, entity.getDefaultValue());
        assertEquals(Integer.valueOf(4), entity.getTotalItems());
        assertEquals(Integer.valueOf(3), entity.getSyncedItems());
        assertEquals("2026-02-01T00:00:00Z", entity.getLastSyncTimestamp());
        assertEquals("2026-01-02T00:00:00Z", entity.getCreatedTimestamp());
        assertNull(connections[1].getRootMemberId());
        assertNull(connections[1].getConnectionStatus());
    }

    @Test
    public void getTelematicsConnectionsV5PreservesNullAndNumericActiveStates() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("[{'connection_state':null,'connection_state_label':'active'},"
                + "{'connection_state':1,'connection_state_label':'active'}]"));

        TelematicsConnectionV5[] connections = manager.getTelematicsConnectionsV5();

        assertNull(connections[0].getConnectionState());
        assertEquals("active", connections[0].getConnectionStateLabel());
        assertEquals(Integer.valueOf(1), connections[1].getConnectionState());
        assertEquals("active", connections[1].getConnectionStateLabel());
    }

    @Test
    public void getTelematicsConnectionV5RequestsOneObjectByToken() throws Exception {
        TelematicsManager manager = manager();
        String connectionToken = "example token+/=";
        http.respond(200, json("{'id':42,'connection_token':'example token+/=',"
                + "'connection_state':2,'connection_state_label':'degraded'}"));

        TelematicsConnectionV5 connection = manager.getTelematicsConnectionV5(connectionToken);

        http.request().assertEndpoint("GET", WH, "/modules/api/v5.0/telematics/connections")
                .assertApiKeyAsBearer().assertNoBody().assertQuery("connection_token", connectionToken)
                .assertNoQuery("page").assertNoQuery("per_page").assertNoQuery("api_token");
        assertEquals(Long.valueOf(42), connection.getId());
        assertEquals(connectionToken, connection.getConnectionToken());
        assertEquals(Integer.valueOf(2), connection.getConnectionState());
        assertEquals("degraded", connection.getConnectionStateLabel());
    }

    @Test
    public void getTelematicsConnectionV5ReportsUnknownTokensWithoutDisclosingThem() {
        TelematicsManager manager = manager();
        String token = "UNKNOWN-CONNECTION-42";
        http.respond(404, json("{'message':'Not found'}"));

        APIException error = http.expectApiException(() -> manager.getTelematicsConnectionV5(token));

        assertEquals(404, error.getStatusCode());
        assertFalse(error.getMessage().contains(token));
        assertFalse(error.getUrl().contains(token));
    }

    @Test
    public void getTelematicsConnectionV5RejectsMissingTokensBeforeSending() {
        TelematicsManager manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.getTelematicsConnectionV5(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getTelematicsConnectionV5(""));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getTelematicsConnectionV5("   "));
        http.assertNoRequests();
    }

    @Test
    public void createTelematicsConnectionV5SendsTheVendorKeyAsVendorApiKey() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'id':7,'name':'Example connection','vendor_id':55,'connection_token':'CONNECTION-1',"
                + "'is_enabled':true,'metadata':{'depot':'North'}}"));
        TelematicsConnection connection = credentialsWithVendorKey();
        connection.setHost("fleet.example.com");
        connection.setVehiclePositionRefreshRate(60);
        connection.setMaxIdleTime(90);
        connection.setValidateRemoteCredentials("false");
        connection.setMetadata(metadata());

        TelematicsConnection created = manager.createTelematicsConnectionV5(connection);

        http.request().assertEndpoint("POST", WH, "/modules/api/v5.0/telematics/connections").assertApiKeyAsBearer()
                .assertContentType("application/json; charset=UTF-8")
                .assertJson("vendor_api_key", "VENDOR-KEY").assertJsonLacks("api_key", "api_token", "connection_token")
                .assertJson("name", "Example connection").assertJson("vendor", "example-fleet")
                .assertJson("vendor_id", 55).assertJson("host", "fleet.example.com")
                .assertJson("account_id", "ACCOUNT-1").assertJson("username", "fleet-user")
                .assertJson("password", "vendor-password").assertJson("vehicle_position_refresh_rate", 60)
                .assertJson("max_idle_time", 90).assertJson("is_enabled", true)
                .assertJson("validate_remote_credentials", false)
                .assertJson("metadata", "{\"depot\":\"North\",\"old_key\":null}");
        assertTrue(http.request().getQueryParameters().isEmpty());
        assertEquals("CONNECTION-1", created.getConnectionToken());
        assertEquals(Integer.valueOf(1), created.getIsEnabled());
        assertEquals("North", created.getMetadata().get("depot"));
    }

    @Test
    public void updateTelematicsConnectionV5PatchesWithTheTokenInTheQuery() throws Exception {
        TelematicsManager manager = manager();
        http.respondToAll(200, json("{'connection_token':'CONNECTION-1','is_enabled':false}"));
        TelematicsConnection change = new TelematicsConnection();
        change.setIsEnabled(0);
        change.setValidateRemoteCredentials("1");
        TelematicsConnection other = new TelematicsConnection();
        other.setValidateRemoteCredentials("TRUE");
        TelematicsConnection unknown = new TelematicsConnection();
        unknown.setValidateRemoteCredentials("later");
        TelematicsConnection off = new TelematicsConnection();
        off.setValidateRemoteCredentials("0");

        TelematicsConnection updated = manager.updateTelematicsConnectionV5("CONNECTION-1", change);
        manager.updateTelematicsConnectionV5("CONNECTION-1", other);
        manager.updateTelematicsConnectionV5("CONNECTION-1", unknown);
        manager.updateTelematicsConnectionV5("CONNECTION-1", off);
        manager.updateTelematicsConnectionV5("CONNECTION-1", new TelematicsConnection());

        // PATCH is the spec's partial update; its PUT requires the five credential fields.
        http.request(0).assertEndpoint("PATCH", WH, "/modules/api/v5.0/telematics/connections").assertApiKeyAsBearer()
                .assertQuery("connection_token", "CONNECTION-1")
                .assertJson("is_enabled", false).assertJson("validate_remote_credentials", true)
                .assertJsonLacks("vendor_api_key", "name", "metadata");
        http.request(1).assertJson("validate_remote_credentials", true);
        http.request(2).assertJson("validate_remote_credentials", "later");
        http.request(3).assertJson("validate_remote_credentials", false);
        assertTrue(http.request(4).jsonKeys().isEmpty());
        assertEquals(Integer.valueOf(0), updated.getIsEnabled());
    }

    @Test
    public void v5ConnectionMethodsRequireTheConnectionAndTheToken() {
        final TelematicsManager manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.createTelematicsConnectionV5(null));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.updateTelematicsConnectionV5("CONNECTION-1", null));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.updateTelematicsConnectionV5(null, credentials()));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.updateTelematicsConnectionV5("", credentials()));
        http.assertNoRequests();
    }

    @Test
    public void isEnabledIsReadFromNumbersBooleansAndText() {
        Gson gson = new Gson();

        assertEquals(Integer.valueOf(1), gson.fromJson("{\"is_enabled\":1}", TelematicsConnection.class)
                .getIsEnabled());
        assertEquals(Integer.valueOf(0), gson.fromJson("{\"is_enabled\":false}", TelematicsConnection.class)
                .getIsEnabled());
        assertEquals(Integer.valueOf(1), gson.fromJson("{\"is_enabled\":\"True\"}", TelematicsConnection.class)
                .getIsEnabled());
        assertEquals(Integer.valueOf(0), gson.fromJson("{\"is_enabled\":\"false\"}", TelematicsConnection.class)
                .getIsEnabled());
        assertEquals(Integer.valueOf(0), gson.fromJson("{\"is_enabled\":\"0\"}", TelematicsConnection.class)
                .getIsEnabled());
        assertNull(gson.fromJson("{\"is_enabled\":null}", TelematicsConnection.class).getIsEnabled());
        assertTrue(gson.toJson(credentials()).contains("\"is_enabled\":1"));
        assertFalse(gson.toJson(new TelematicsConnection()).contains("is_enabled"));
        assertTrue(new GsonBuilder().serializeNulls().create().toJson(new TelematicsConnection())
                .contains("\"is_enabled\":null"));
    }

    @Test
    public void anyIsEnabledValueReadsAsAFlagWithoutFailingTheReply() throws Exception {
        TelematicsManager manager = manager();
        Gson gson = new Gson();
        // Whole numbers are kept; other numbers and text read as 1 or 0, as LenientBooleanAdapter reads them.
        String[][] cases = {{"1.0", "1"}, {"0.0", "0"}, {"2", "2"}, {"0.5", "1"}, {"1e0", "1"}, {"\"1.0\"", "1"},
            {"\"yes\"", "1"}, {"\"on\"", "1"}, {"\"sometimes\"", "0"}, {"\"\"", "0"}, {"\" 3 \"", "3"}};
        for (String[] c : cases) {
            assertEquals(c[0], Integer.valueOf(c[1]),
                    gson.fromJson("{\"is_enabled\":" + c[0] + "}", TelematicsConnection.class).getIsEnabled());
        }
        http.respond(200, json("{'connection_token':'CONNECTION-1','is_enabled':'sometimes'}"));

        TelematicsConnection fetched = manager.getTelematicsConnection(TOKEN, "CONNECTION-1");

        assertEquals("CONNECTION-1", fetched.getConnectionToken());
        assertEquals(Integer.valueOf(0), fetched.getIsEnabled());
    }

    /** Regression: an {@code is_enabled} sent as an object or an array failed the whole reply. */
    @Test
    public void anIsEnabledObjectOrArrayIsSkippedAndReadsAsNull() throws Exception {
        TelematicsManager manager = manager();
        Gson gson = new Gson();
        for (String shape : new String[] {"{}", "{\"value\":1}", "[]", "[1]", "[{\"a\":[true]}]"}) {
            TelematicsConnection read = gson.fromJson("{\"is_enabled\":" + shape + ",\"vendor_id\":7}",
                    TelematicsConnection.class);
            assertNull(shape, read.getIsEnabled());
            assertEquals("the fields after it are still read: " + shape, Integer.valueOf(7), read.getVendorID());
        }
        http.respond(200, json("{'is_enabled':{'on':true},'connection_token':'CONNECTION-1'}"));

        TelematicsConnection fetched = manager.getTelematicsConnection(TOKEN, "CONNECTION-1");

        assertEquals("CONNECTION-1", fetched.getConnectionToken());
        assertNull(fetched.getIsEnabled());
    }

    @Test
    public void metadataKeepsWholeNumbersOnARoundTrip() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'connection_token':'CONNECTION-1','metadata':{'fleet_id':12345,"
                + "'big_id':9007199254740993,'ratio':0.5,'whole_double':2.0,'nested':{'id':7},'list':[1,2.5],"
                + "'name':'North','gone':null}}"))
                .respond(200, json("{'connection_token':'CONNECTION-1','metadata':[]}"))
                .respond(200, json("{'connection_token':'CONNECTION-1'}"));

        TelematicsConnection fetched = manager.getTelematicsConnection(TOKEN, "CONNECTION-1");
        TelematicsConnection emptyMetadata = manager.getTelematicsConnection(TOKEN, "CONNECTION-1");
        TelematicsConnection change = new TelematicsConnection();
        change.setMetadata(fetched.getMetadata());
        manager.updateTelematicsConnectionV5("CONNECTION-1", change);

        Map<String, Object> metadata = fetched.getMetadata();
        assertEquals(12345L, metadata.get("fleet_id"));
        assertEquals("no digits lost above 2^53", 9007199254740993L, metadata.get("big_id"));
        assertEquals(0.5, metadata.get("ratio"));
        assertEquals("a number written with a fraction stays a Double", 2.0, metadata.get("whole_double"));
        assertEquals(Collections.singletonMap("id", 7L), metadata.get("nested"));
        assertEquals(Arrays.asList(1L, 2.5), metadata.get("list"));
        assertTrue(metadata.containsKey("gone"));
        assertTrue(emptyMetadata.getMetadata().isEmpty());
        http.request(2).assertJson("metadata", "{\"fleet_id\":12345,\"big_id\":9007199254740993,\"ratio\":0.5,"
                + "\"whole_double\":2.0,\"nested\":{\"id\":7},\"list\":[1,2.5],\"name\":\"North\","
                + "\"gone\":null}");
    }

    @Test
    public void updateDeleteAndGetConnectionSendTheConnectionToken() throws Exception {
        TelematicsManager manager = manager();
        http.respondToAll(200, Fixtures.read("telematics_connection.json"));

        manager.updateTelematicsConnection(TOKEN, "CONNECTION-1", credentials());
        manager.deleteTelematicsConnection(TOKEN, "CONNECTION-1");
        TelematicsConnection fetched = manager.getTelematicsConnection(TOKEN, "CONNECTION-1");

        http.request(0).assertEndpoint("PUT", API, CONNECTIONS_EP).assertQuery("connection_token", "CONNECTION-1")
                .assertQuery("api_token", TOKEN).assertForm("username", "fleet-user");
        http.request(1).assertEndpoint("DELETE", API, CONNECTIONS_EP).assertQuery("connection_token", "CONNECTION-1")
                .assertNoBody();
        http.request(2).assertEndpoint("GET", API, CONNECTIONS_EP).assertQuery("connection_token", "CONNECTION-1");
        assertEquals("Example connection", fetched.getName());
    }

    @Test
    public void getTelematicsVendorSendsTheToken() throws Exception {
        TelematicsManager manager = manager();
        http.respondWithFixture(200, "telematics_vendors.json");

        TelematicsVendor[] vendors = manager.getTelematicsVendor(TOKEN);

        http.request().assertEndpoint("GET", API, "/api.v4/telematics/vendors.php").assertQuery("api_token", TOKEN);
        assertEquals("Example Fleet", vendors[0].getTitle());
        assertEquals("password", vendors[0].getCredentials().get(1).getName());
    }

    @Test
    public void vendorCredentialDefaultIsReadUnderBothNames() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("[{'id':'55','credentials':[{'name':'host','default':'fleet.example.com'},"
                + "{'name':'region','defaut':'eu'},{'name':'api_key'}]}]"));

        TelematicsVendor[] vendors = manager.getTelematicsVendor(TOKEN);

        assertEquals("fleet.example.com", vendors[0].getCredentials().get(0).getDefaut());
        assertEquals("eu", vendors[0].getCredentials().get(1).getDefaut());
        assertNull(vendors[0].getCredentials().get(2).getDefaut());
    }

    @Test
    public void connectionErrorBecomesApiException() {
        final TelematicsManager manager = manager();
        http.respondWithFixture(400, "error_400.json");

        http.expectApiException(() -> manager.getTelematicsConnection(TOKEN, "CONNECTION-1"));
    }

    // ------------------------------------------------------------------ vendors (retired host)

    /** Expects a call on the retired host to throw without sending anything. */
    private void assertRetired(MockHttp.Call call) {
        APIException error = http.expectApiException(call);
        assertEquals(TelematicsManager.RETIRED_HOST_MESSAGE, error.getMessage());
        assertTrue(error.getMessage(), error.getMessage().contains("getTelematicsVendorsV5"));
        http.assertNoRequests();
    }

    @Test
    @SuppressWarnings("deprecation")
    public void retiredHostMethodsThrowWithoutSendingTheKey() {
        final TelematicsManager manager = manager();
        http.respondToAll(200, Fixtures.read("telematics_vendors_info.json"));

        assertRetired(manager::getTelematicsVendorsInfo);
        assertRetired(() -> manager.getTelematicsVendorInfo("55"));
        assertRetired(() -> manager.searchVendorByCountry("GB"));
        assertRetired(() -> manager.searchVendorByCountry("GB", "2", "10"));
        assertRetired(() -> manager.searchVendorBySize("global"));
        assertRetired(() -> manager.searchVendorBySize("global", "1", "5"));
        assertRetired(() -> manager.searchVendorByKeyWord("fleet"));
        assertRetired(() -> manager.searchVendorByKeyWord("fleet", "1", "5"));
        assertRetired(() -> manager.searchVendorByFeature("satellite"));
        assertRetired(() -> manager.searchVendorByFeature("satellite", "1", "5"));
        assertRetired(() -> manager.compareTelematicsVendors("55,56"));
    }

    @Test
    public void retiredHostModelsStillParse() {
        TelematicsVendorsInfo info = new Gson().fromJson(
                Fixtures.read("telematics_vendors_info.json"), TelematicsVendorsInfo.class);

        assertEquals(2, info.getVendors().size());
        assertEquals("engine-hours", info.getVendors().get(0).getFeatures().get(1).getSlug());
    }

    // ------------------------------------------------------------------ V5 vendors

    @Test
    public void getTelematicsVendorsV5ListsTheCatalog() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'data':[{'id':'55','name':'Example Fleet','slug':'example-fleet','is_integrated':true,"
                + "'size':'global','features':[{'id':'1','name':'Satellite'}]}]}"));

        TelematicsVendorsV5Response vendors = manager.getTelematicsVendorsV5();

        http.request().assertEndpoint("GET", WH, "/modules/api/v5.0/telematics/vendors/all").assertApiKeyAsBearer()
                .assertNoBody();
        assertTrue("no filters, no query", http.request().getQueryParameters().isEmpty());
        assertEquals("Example Fleet", vendors.getData().get(0).getName());
        assertEquals(Boolean.TRUE, vendors.getData().get(0).getIsIntegrated());
        assertEquals("Satellite", vendors.getData().get(0).getFeatures().get(0).getName());
    }

    @Test
    public void getTelematicsVendorsV5SendsTheFilters() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'data':[]}")).respond(200, json("{'data':[]}"));
        TelematicsVendorsV5Request filters = new TelematicsVendorsV5Request().setSearch("fleet").setCountry("US")
                .setFeature("satellite").setFeatures(Arrays.asList("gps", "engine hours")).setSize("global")
                .setIsIntegrated(true).setDisplayHidden(false).setPage(2).setPerPage(50);

        manager.getTelematicsVendorsV5(filters);
        manager.getTelematicsVendorsV5(new TelematicsVendorsV5Request());

        http.request(0).assertQuery("search", "fleet").assertQuery("country", "US").assertQuery("feature", "satellite")
                .assertQueryValues("features[]", "gps", "engine hours").assertQuery("size", "global")
                .assertQuery("is_integrated", "1").assertQuery("display_hidden", "0")
                .assertQuery("page", "2").assertQuery("per_page", "50");
        assertTrue(http.request(1).getQueryParameters().isEmpty());
    }

    @Test
    public void getTelematicsVendorV5GetsOneVendor() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'id':55,'is_enabled':true,'is_readonly':false,'name':'tomtom','title':'TomTom',"
                + "'icon':null,'hint':'Use the API key',"
                + "'created_at':'2026-01-01T00:00:00Z','updated_at':'2026-02-01T00:00:00Z',"
                + "'sync_entities':[{'id':'vehicles','alias':'vehicles','title':'Vehicles','default_value':true}],"
                + "'credentials':[{'name':'api_key','is_required':true,'default':null}]}"));

        TelematicsVendorV5 vendor = manager.getTelematicsVendorV5(55);

        http.request().assertEndpoint("GET", WH, "/modules/api/v5.0/telematics/vendors").assertQuery("vendor_id", "55")
                .assertApiKeyAsBearer();
        assertEquals(Long.valueOf(55), vendor.getId());
        assertEquals(Boolean.TRUE, vendor.getIsEnabled());
        assertEquals(Boolean.FALSE, vendor.getIsReadonly());
        assertEquals("tomtom", vendor.getName());
        assertEquals("TomTom", vendor.getTitle());
        assertNull(vendor.getIcon());
        assertEquals("Use the API key", vendor.getHint());
        assertEquals("2026-01-01T00:00:00Z", vendor.getCreatedAt());
        assertEquals("2026-02-01T00:00:00Z", vendor.getUpdatedAt());
        assertEquals("vehicles", vendor.getSyncEntities().get(0).getAlias());
        assertEquals("Vehicles", vendor.getSyncEntities().get(0).getTitle());
        assertEquals("vehicles", vendor.getSyncEntities().get(0).getId());
        assertEquals(Boolean.TRUE, vendor.getSyncEntities().get(0).getDefaultValue());
        assertEquals("api_key", vendor.getCredentials().get(0).getName());
        assertEquals(Boolean.TRUE, vendor.getCredentials().get(0).getIsRequired());
        assertNull(vendor.getCredentials().get(0).getDefaultValue());
    }

    @Test
    public void v5VendorErrorBecomesApiException() {
        final TelematicsManager manager = manager();
        http.respond(404, json("{'status':false,'code':404,'messages':{'vendor_id':['Not found']}}"));

        APIException error = http.expectApiException(() -> manager.getTelematicsVendorV5(99));

        assertEquals(404, error.getStatusCode());
    }
}
