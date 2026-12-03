package com.route4me.sdk;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.http.Route4MeRedirectStrategy;
import com.route4me.sdk.queryconverter.QueryParameter;
import com.route4me.sdk.testsupport.EndpointRegistry;
import com.route4me.sdk.testsupport.MockHttp;
import com.route4me.sdk.utils.Sanitizer;
import org.apache.http.HttpEntity;
import org.apache.http.HttpVersion;
import org.apache.http.NameValuePair;
import org.apache.http.client.RedirectException;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.InputStreamEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.message.BasicStatusLine;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mockito;

import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.URI;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link Manager}: how it builds requests, sends them through the HTTP
 * client, and turns responses and errors into results or {@link APIException}s.
 *
 * <p>The tests call the protected request methods directly; this class is in the same
 * package as {@code Manager}.
 */
public class ManagerTest {

    /** A registry endpoint that accepts any method. */
    private static final String PATH = "/api.v4/route.php";

    @Rule
    public final MockHttp http = new MockHttp();

    /** A concrete manager with no behaviour of its own. */
    static final class TestManager extends Manager {
        TestManager(String apiKey) {
            super(apiKey);
        }

        TestManager(String apiKey, boolean disableRedirects) {
            super(apiKey, disableRedirects);
        }

        TestManager(String apiKey, boolean disableRedirects, String callBackURL) {
            super(apiKey, disableRedirects, callBackURL);
        }

        TestManager(String apiKey, GsonBuilder builder) {
            super(apiKey, builder);
        }

        TestManager(String apiKey, String proxyHost, int proxyPort, String proxySchema) {
            super(apiKey, proxyHost, proxyPort, proxySchema);
        }

        TestManager(String apiKey, String proxyHost, int proxyPort, String proxySchema, boolean disableRedirects) {
            super(apiKey, proxyHost, proxyPort, proxySchema, disableRedirects);
        }
    }

    /** Query parameters, converted by {@code QueryConverter}. */
    static final class Params {
        @QueryParameter("limit")
        private Integer limit = 5;
        @QueryParameter("active")
        private Boolean active = Boolean.TRUE;
        @QueryParameter("skipped")
        private String skipped;
    }

    /** V5 query parameters: a list, a one-element array, a nested list, a map and a flag. */
    static final class ArrayParams {
        @QueryParameter("ids")
        private List<String> ids = Arrays.asList("1", "2");
        @QueryParameter("one")
        private String[] one = {"only"};
        @QueryParameter("order_by")
        private List<List<String>> orderBy = Collections.singletonList(Arrays.asList("name", "asc"));
        @QueryParameter("filters")
        private Map<String, Object> filters = new LinkedHashMap<>();
        @QueryParameter("active")
        private Boolean active = Boolean.FALSE;
        @QueryParameter("page")
        private Integer page = 2;

        ArrayParams() {
            filters.put("status", Arrays.asList(1, 2));
            filters.put("search", "x");
        }
    }

    /** A list query parameter only. */
    static final class ListParams {
        @QueryParameter("ids")
        private List<String> ids = Arrays.asList("1", "2");
    }

    /** A request body with one annotated and one plain field. */
    static final class Body {
        @SerializedName("route_name")
        private String routeName = "Morning";
        private String internalNote = "plain field";
    }

    /** A response type. */
    static final class Reply {
        @SerializedName("route_id")
        private String routeId;
        @SerializedName("count")
        private int count;
    }

    /** Returns a builder for {@link #PATH} on the V4 API host. */
    private static URIBuilder builder() {
        return Manager.defaultBuilder(PATH);
    }

    /** Returns a builder for {@code path} on the V5 host. */
    private static URIBuilder wh(String path) {
        return new URIBuilder().setScheme("https").setHost("wh.route4me.com").setPath(path);
    }

    /** Returns a manager that sends its requests to the mocked client. */
    private TestManager manager() {
        return http.install(new TestManager(MockHttp.API_KEY));
    }

    // ------------------------------------------------------------------ request building

    @Test
    public void defaultBuilderTargetsTheV4ApiHostOverHttps() {
        URIBuilder builder = Manager.defaultBuilder("/api.v4/order.php");
        assertEquals("https", builder.getScheme());
        assertEquals("api.route4me.com", builder.getHost());
        assertEquals("/api.v4/order.php", builder.getPath());
    }

    @Test
    public void v5BuilderTargetsTheV5ApiHostOverHttpsAndEncodesSegments() throws Exception {
        URIBuilder builder = Manager.v5Builder(Manager.V5_BASE + "/vehicles", "a..b c?d#e");
        assertEquals("https", builder.getScheme());
        assertEquals("wh.route4me.com", builder.getHost());
        assertEquals("https://wh.route4me.com/modules/api/v5.0/vehicles/a..b%20c%3Fd%23e", builder.build().toString());
        assertEquals("/modules/api/v5.0/orders", Manager.v5Builder(Manager.V5_BASE + "/orders").getPath());
        http.expectThrows(IllegalArgumentException.class, () -> Manager.v5Builder(Manager.V5_BASE + "/vehicles", ".."));
    }

    @Test
    public void v5BuilderRefusesASegmentWithASlashOrBackslash() {
        // Some front ends decode %2F and %5C before they resolve "..", so encoding is not enough.
        for (String id : new String[] {"a/../b", "../users", "a/b", "/", "a\\..\\b", "..\\users", "\\"}) {
            IllegalArgumentException error = http.expectThrows(IllegalArgumentException.class,
                    () -> Manager.v5Builder(Manager.V5_BASE + "/vehicles", "V1", id));
            assertTrue(error.getMessage(), error.getMessage().startsWith("Invalid value for a URL path segment"));
        }
        http.assertNoRequests();
    }

    /** Regression: {@code ..;x} went out unencoded, and servers that drop {@code ;params} read it as {@code ..}. */
    @Test
    public void v5BuilderRefusesASegmentWithASemicolon() {
        for (String id : new String[] {"..;x", ".;", "..;", ";", "a;b", "V1;jsessionid=1"}) {
            IllegalArgumentException error = http.expectThrows(IllegalArgumentException.class,
                    () -> Manager.v5Builder(Manager.V5_BASE + "/vehicles", "V1", id));
            assertTrue(error.getMessage(), error.getMessage().startsWith("Invalid value for a URL path segment"));
        }
        http.assertNoRequests();
    }

    /** A reply with a boolean that the API sends as a number. */
    static final class FlagReply {
        @SerializedName("is_predefined")
        private Boolean predefined;
    }

    @Test
    public void bothMappersReadBooleansSentAsNumbers() throws Exception {
        http.respondToAll(200, json("{'is_predefined':1}"));
        TestManager plain = manager();
        TestManager custom = http.install(new TestManager(MockHttp.API_KEY, new GsonBuilder()));

        assertTrue(plain.makeRequest(RequestMethod.GET, builder(), "", FlagReply.class).predefined);
        assertTrue(custom.makeRequest(RequestMethod.GET, builder(), "", FlagReply.class).predefined);
    }

    @Test
    public void getSendsApiKeyQueryAndUserAgentAndParsesTheJson() throws Exception {
        TestManager manager = manager();
        http.respond(200, json("{'route_id':'R1','count':3}"));
        URIBuilder builder = builder();
        builder.setParameter("route_id", "R1");

        Reply reply = manager.makeRequest(RequestMethod.GET, builder, "", Reply.class);

        assertEquals("R1", reply.routeId);
        assertEquals(3, reply.count);
        http.request()
                .assertEndpoint("GET", "api.route4me.com", PATH)
                .assertQuery("route_id", "R1")
                .assertApiKeyInQuery()
                .assertHeader("User-Agent", "Route4Me Java SDK")
                .assertNoBody();
        assertNull(http.request().header("Content-Type"));
        assertEquals("the client is kept for the next request", 0, http.closeCount());
    }

    @Test
    public void theCallersBuilderIsNotChanged() throws Exception {
        TestManager manager = http.install(new TestManager(MockHttp.API_KEY, true, "https://example.com/done"));
        http.respond(200, "{}").respond(200, "{}");
        URIBuilder builder = builder();
        builder.setParameter("route_id", "R1");

        manager.makeRequest(RequestMethod.GET, builder, "", Reply.class);
        manager.makeRequest(RequestMethod.GET, builder, "", Reply.class);

        assertEquals(1, builder.getQueryParams().size());
        for (int i = 0; i < 2; i++) {
            http.request(i).assertApiKeyInQuery().assertQuery("redirect", "0")
                    .assertQuery("optimized_callback_url", "https://example.com/done").assertQuery("route_id", "R1");
        }
    }

    @Test
    public void v5RequestsSendTheKeyAsABearerToken() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}").respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, wh("/modules/api/v5.0/vehicles"), "", Reply.class);
        manager.makeRequest(RequestMethod.POST, wh("/modules/api/v5.1/routes"), "{}", Reply.class);

        http.request(0).assertApiKeyAsBearer().assertHeader("Authorization", "Bearer " + MockHttp.API_KEY);
        http.request(1).assertApiKeyAsBearer();
    }

    @Test
    public void v5RequestsAskForJsonFirst() throws Exception {
        TestManager manager = manager();
        TestManager keyless = http.install(new TestManager(null));
        http.respondToAll(200, "{}");

        manager.makeRequest(RequestMethod.GET, wh("/modules/api/v5.0/vehicles"), "", Reply.class);
        manager.makeRequest(RequestMethod.POST, wh("/modules/api/v5.1/routes"), "{}", Reply.class);
        keyless.makeRequest(RequestMethod.GET, wh("/modules/api/v5.0/vehicles"), "", Reply.class);

        for (int i = 0; i < 3; i++) {
            http.request(i).assertHeader("Accept", "application/json, */*;q=0.8");
        }
    }

    @Test
    public void otherRequestsSendNoAcceptHeader() throws Exception {
        TestManager manager = manager();
        http.respondToAll(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);
        manager.makeRequest(RequestMethod.GET, wh("/modules/api/vehicles"), "", Reply.class);
        manager.makeRequest(RequestMethod.GET, wh("/api.v4/note_custom_types.php"), "", Reply.class);

        for (int i = 0; i < 3; i++) {
            assertNull(http.request(i).toString(), http.request(i).header("Accept"));
        }
    }

    @Test
    public void otherRequestsToTheApiHostsKeepTheKeyInTheQuery() throws Exception {
        TestManager manager = manager();
        http.respondToAll(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);
        manager.makeRequest(RequestMethod.GET, wh("/modules/api/vehicles"), "", Reply.class);
        manager.makeRequest(RequestMethod.GET, wh("/api.v4/note_custom_types.php"), "", Reply.class);

        for (int i = 0; i < 3; i++) {
            http.request(i).assertApiKeyInQuery();
        }
    }

    @Test
    public void requestsToOtherHostsCarryNoKey() throws Exception {
        TestManager manager = manager();
        http.respondToAll(200, "{}");
        URIBuilder rapid = new URIBuilder().setScheme("https").setHost("rapid.route4me.com").setPath("/timezone");

        manager.makeRequest(RequestMethod.GET, rapid, "", Reply.class);
        manager.makeRequest(RequestMethod.POST, rapid, "{}", Reply.class);

        for (int i = 0; i < 2; i++) {
            http.request(i).assertNoQuery("api_key");
            assertNull(http.request(i).header("Authorization"));
        }
    }

    @Test
    public void onlyTheRoute4MeApiHostsReceiveTheKey() {
        assertTrue(Manager.takesApiKey("https", "api.route4me.com", -1));
        assertTrue(Manager.takesApiKey("https", "WH.route4me.com", 443));
        assertFalse(Manager.takesApiKey("https", "telematics.route4me.com", -1));
        assertFalse(Manager.takesApiKey("https", "rapid.route4me.com", -1));
        assertFalse(Manager.takesApiKey("https", "api.route4me.com.example.com", -1));
        assertFalse(Manager.takesApiKey("https", null, -1));
    }

    @Test
    public void theKeyHostsAndTheRedirectHostsAreOneList() {
        assertEquals("widening this list sends the key to another host: check SECURITY.md first",
                Arrays.asList("api.route4me.com", "wh.route4me.com"), Route4MeRedirectStrategy.ALLOWED_HOSTS);
        assertTrue("URLs are built on a key host", Manager.takesApiKey("https", builder().getHost(), -1));
        assertTrue("URLs are built on a key host", Manager.takesApiKey("https", wh("/x").getHost(), -1));
        List<String> hosts = new ArrayList<>(EndpointRegistry.load().getAllowedHosts());
        hosts.addAll(Arrays.asList("telematics.route4me.com", "route4me.com", "API.Route4Me.com", "example.com"));
        for (String host : hosts) {
            assertEquals(host, Route4MeRedirectStrategy.isAllowed(URI.create("https://" + host + "/x")),
                    Manager.takesApiKey("https", host, -1));
        }
    }

    @Test
    public void theKeyIsNeverSentWithoutTlsOrOnAnotherPort() {
        assertFalse(Manager.takesApiKey("http", "api.route4me.com", -1));
        assertFalse(Manager.takesApiKey("http", "wh.route4me.com", 80));
        assertFalse(Manager.takesApiKey(null, "api.route4me.com", -1));
        assertFalse(Manager.takesApiKey("https", "api.route4me.com", 8443));
        assertFalse(Manager.takesApiKey("https", "wh.route4me.com", 80));
    }

    @Test
    public void managerWithoutKeySendsNoAuthorizationHeader() throws Exception {
        TestManager manager = http.install(new TestManager(null));
        http.respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, wh("/modules/api/v5.0/vehicles"), "", Reply.class);

        assertNull(http.request().header("Authorization"));
        http.request().assertNoQuery("api_key");
    }

    @Test
    public void onlyV5PathsOnTheV5HostUseTheBearerToken() {
        assertTrue(Manager.sendsKeyAsBearerToken("wh.route4me.com", "/modules/api/v5.0/vehicles"));
        assertTrue(Manager.sendsKeyAsBearerToken("WH.ROUTE4ME.COM", "/modules/api/v5.1/routes"));
        assertTrue(Manager.sendsKeyAsBearerToken("wh.route4me.com", "/modules/api/v5.0"));
        assertFalse(Manager.sendsKeyAsBearerToken("wh.route4me.com", "/modules/api/v5.00/vehicles"));
        assertFalse(Manager.sendsKeyAsBearerToken("wh.route4me.com", "/modules/api/vehicles"));
        assertFalse(Manager.sendsKeyAsBearerToken("wh.route4me.com", "/api/v5.0/geotab-integration/x"));
        assertFalse(Manager.sendsKeyAsBearerToken("api.route4me.com", "/modules/api/v5.0/vehicles"));
        assertFalse(Manager.sendsKeyAsBearerToken(null, "/modules/api/v5.0/vehicles"));
        assertFalse(Manager.sendsKeyAsBearerToken("wh.route4me.com", null));
    }

    @Test
    public void managerWithoutKeySendsNoApiKey() throws Exception {
        TestManager manager = http.install(new TestManager(null));
        http.respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        http.request().assertNoQuery("api_key");
    }

    @Test
    public void disabledRedirectsAddRedirectZeroAndStillUseTheInstalledClient() throws Exception {
        TestManager manager = http.install(new TestManager(MockHttp.API_KEY, true));
        http.respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        http.request().assertQuery("redirect", "0").assertApiKeyInQuery();
    }

    @Test
    public void callbackUrlIsSentAsQueryParameter() throws Exception {
        TestManager manager = http.install(new TestManager(MockHttp.API_KEY, false, "https://example.com/done"));
        http.respond(200, "{}").respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);
        manager.setCallBackURL("https://example.com/other");
        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        http.request(0).assertQuery("optimized_callback_url", "https://example.com/done").assertNoQuery("redirect");
        http.request(1).assertQuery("optimized_callback_url", "https://example.com/other");
        assertEquals("https://example.com/other", manager.getCallBackURL());
    }

    @Test
    public void proxySettingsAreAppliedToEveryRequest() throws Exception {
        TestManager plain = http.install(new TestManager(MockHttp.API_KEY, "proxy.example.com", 3128, "http"));
        TestManager noRedirects = http.install(
                new TestManager(MockHttp.API_KEY, "proxy.example.com", 3128, "https", true));
        http.respond(200, "{}").respond(200, "{}");

        plain.makeRequest(RequestMethod.GET, builder(), "", Reply.class);
        noRedirects.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        assertEquals("http://proxy.example.com:3128", http.request(0).getProxy());
        http.request(0).assertNoQuery("redirect");
        assertEquals("https://proxy.example.com:3128", http.request(1).getProxy());
        http.request(1).assertQuery("redirect", "0");
    }

    @Test
    public void defaultGsonSerializesEveryField() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");

        manager.makeJSONRequest(RequestMethod.POST, builder(), new Body(), Reply.class);

        http.request().assertJson("route_name", "Morning").assertJson("internalNote", "plain field");
    }

    @Test
    public void gsonBuilderConstructorSkipsFieldsWithoutSerializedName() throws Exception {
        TestManager manager = http.install(new TestManager(MockHttp.API_KEY, new GsonBuilder()));
        http.respond(200, "{}");

        manager.makeJSONRequest(RequestMethod.POST, builder(), new Body(), Reply.class);

        http.request().assertJson("route_name", "Morning").assertJsonLacks("internalNote");
    }

    // ------------------------------------------------------------------ request bodies

    @Test
    public void formBodyIsUrlEncoded() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");
        List<NameValuePair> form = Arrays.<NameValuePair>asList(
                new BasicNameValuePair("route_name", "Morning run"), new BasicNameValuePair("to", "none"));

        manager.makeRequest(RequestMethod.POST, builder(), form, Reply.class);

        http.request()
                .assertMethod("POST")
                .assertContentType("application/x-www-form-urlencoded")
                .assertForm("route_name", "Morning run")
                .assertForm("to", "none");
    }

    @Test
    public void formBodyIsEncodedAsUtf8() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");
        List<NameValuePair> form = Arrays.<NameValuePair>asList(
                new BasicNameValuePair("strNoteContents", "Caf\u00e9 \u2713 \u6771\u4eac"));

        manager.makeRequest(RequestMethod.POST, builder(), form, Reply.class);

        http.request().assertContentType("application/x-www-form-urlencoded; charset=UTF-8")
                .assertForm("strNoteContents", "Caf\u00e9 \u2713 \u6771\u4eac");
        assertTrue(http.request().getBody(), http.request().getBody().contains("Caf%C3%A9+%E2%9C%93"));
    }

    @Test
    public void nullStringBodyWithClassSendsNoBodyAndParsesTheResponse() throws Exception {
        TestManager manager = manager();
        http.respond(200, json("{'route_id':'R1'}"));

        Reply reply = manager.makeRequest(RequestMethod.GET, builder(), (String) null, Reply.class);

        assertEquals("R1", reply.routeId);
        http.request().assertMethod("GET").assertNoBody();
        assertNull(http.request().header("Content-Type"));
    }

    @Test
    public void nullStringBodyWithTypeSendsNoBodyAndParsesTheResponse() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, json("[{'route_id':'R1'}]"));

        List<Reply> replies = manager.makeRequest(RequestMethod.DELETE, builder(), (String) null, listOfReplies);

        assertEquals(1, replies.size());
        assertEquals("R1", replies.get(0).routeId);
        http.request().assertMethod("DELETE").assertNoBody();
        assertNull(http.request().header("Content-Type"));
    }

    @Test
    public void stringBodyIsSentUnchangedAndEmptyStringMeansNoBody() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}").respond(200, "{}");

        manager.makeRequest(RequestMethod.PUT, builder(), "{\"a\":1}", Reply.class);
        manager.makeRequest(RequestMethod.DELETE, builder(), "", Reply.class);

        assertEquals("{\"a\":1}", http.request(0).getBody());
        http.request(0).assertMethod("PUT").assertContentType("application/json; charset=UTF-8");
        http.request(1).assertMethod("DELETE").assertNoBody();
    }

    @Test
    public void typeOverloadsParseGenericResponses() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, json("[{'route_id':'R1'},{'route_id':'R2'}]"))
                .respond(200, json("[{'route_id':'R3'}]"))
                .respond(200, "raw text", "text/plain");

        List<Reply> fromString = manager.makeRequest(RequestMethod.GET, builder(), "", listOfReplies);
        List<Reply> fromEntity = manager.makeRequest(RequestMethod.GET, builder(), (HttpEntity) null, listOfReplies);
        String raw = manager.makeRequest(RequestMethod.GET, builder(), (HttpEntity) null);

        assertEquals(2, fromString.size());
        assertEquals("R2", fromString.get(1).routeId);
        assertEquals("R3", fromEntity.get(0).routeId);
        assertEquals("raw text", raw);
    }

    @Test
    public void jsonRequestWithBodyAndParamsSendsBoth() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, json("{'route_id':'R1'}")).respond(200, json("[{'route_id':'R2'}]"));

        Reply reply = manager.makeJSONRequest(RequestMethod.POST, builder(), new Body(), new Params(), Reply.class);
        List<Reply> replies = manager.makeJSONRequest(RequestMethod.PUT, builder(), new Body(), new Params(),
                listOfReplies);

        assertEquals("R1", reply.routeId);
        assertEquals("R2", replies.get(0).routeId);
        for (int i = 0; i < 2; i++) {
            http.request(i)
                    .assertQuery("limit", "5")
                    .assertQuery("active", "1")
                    .assertNoQuery("skipped")
                    .assertContentType("application/json; charset=UTF-8")
                    .assertJson("route_name", "Morning");
        }
    }

    @Test
    public void jsonRequestsDoNotChangeTheCallersBuilder() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, "{}").respond(200, "[]").respond(200, "{}").respond(200, "[]");
        URIBuilder builder = builder().setParameter("route_id", "R1");

        manager.makeJSONRequest(RequestMethod.POST, builder, new Body(), new Params(), Reply.class);
        manager.makeJSONRequest(RequestMethod.PUT, builder, new Body(), new Params(), listOfReplies);
        manager.makeJSONRequest(RequestMethod.GET, builder, new Params(), Reply.class);
        manager.makeJSONRequest(RequestMethod.GET, builder, new Params(), listOfReplies);

        assertEquals("[route_id=R1]", builder.getQueryParams().toString());
        for (int i = 0; i < 4; i++) {
            http.request(i).assertQuery("route_id", "R1").assertQueryValues("limit", "5")
                    .assertQueryValues("active", "1");
        }
    }

    @Test
    public void jsonRequestWithoutParamsSendsTheBodyOnly() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");

        manager.makeJSONRequest(RequestMethod.POST, builder(), new Body(), null, Reply.class);

        http.request().assertNoQuery("limit").assertJson("route_name", "Morning");
    }

    @Test
    public void jsonGetPutsParamsInTheQueryAndSendsNoBody() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, "{}").respond(200, "[]");

        manager.makeJSONRequest(RequestMethod.GET, builder(), new Params(), Reply.class);
        manager.makeJSONRequest(RequestMethod.GET, builder(), new Params(), listOfReplies);

        for (int i = 0; i < 2; i++) {
            http.request(i).assertMethod("GET").assertQuery("limit", "5").assertQuery("active", "1").assertNoBody();
        }
    }

    /** A request object whose query field fails when it is read; Gson skips it, being transient. */
    static final class UnreadableQuery {
        @QueryParameter("ids")
        private transient Iterable<String> ids = () -> {
            throw new IllegalStateException("the query fields were read");
        };
        @SerializedName("route_name")
        private String routeName = "Morning";
    }

    @Test
    public void jsonPostAndPutDoNotReadTheQueryFields() throws Exception {
        final TestManager manager = manager();
        http.respondToAll(200, "{}");

        manager.makeJSONRequest(RequestMethod.POST, builder(), new UnreadableQuery(), Reply.class);
        manager.makeJSONRequest(RequestMethod.PUT, builder(), new UnreadableQuery(), (Type) Reply.class);
        IllegalStateException onGet = http.expectThrows(IllegalStateException.class,
                () -> manager.makeJSONRequest(RequestMethod.GET, builder(), new UnreadableQuery(), Reply.class));

        for (int i = 0; i < 2; i++) {
            http.request(i).assertJson("route_name", "Morning").assertNoQuery("ids");
        }
        assertEquals("the query fields were read", onGet.getMessage());
        assertEquals("only the GET reads the query fields, and fails before sending", 2, http.requestCount());
    }

    @Test
    public void v5JsonGetSendsListsAndMapsWithBracketedKeys() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");

        manager.makeJSONRequest(RequestMethod.GET, wh("/modules/api/v5.0/vehicles"), new ArrayParams(), Reply.class);

        http.request()
                .assertQueryValues("ids[]", "1", "2")
                .assertQueryValues("one[]", "only")
                .assertQueryValues("order_by[0][]", "name", "asc")
                .assertQueryValues("filters[status][]", "1", "2")
                .assertQuery("filters[search]", "x")
                .assertQuery("active", "0")
                .assertQuery("page", "2")
                .assertNoQuery("ids")
                .assertNoQuery("one")
                .assertNoQuery("order_by")
                .assertNoQuery("filters");
    }

    @Test
    public void v4JsonGetKeepsRepeatedPlainKeys() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");

        manager.makeJSONRequest(RequestMethod.GET, builder(), new ListParams(), Reply.class);

        http.request().assertQueryValues("ids", "1", "2").assertNoQuery("ids[]");
    }

    @Test
    public void jsonPostPutsParamsInTheBodyAndNotInTheQuery() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, "{}").respond(200, "[]");

        manager.makeJSONRequest(RequestMethod.POST, builder(), new Params(), Reply.class);
        manager.makeJSONRequest(RequestMethod.PUT, builder(), new Params(), listOfReplies);

        for (int i = 0; i < 2; i++) {
            http.request(i).assertNoQuery("limit").assertJson("limit", 5).assertJson("active", true)
                    .assertJsonLacks("skipped");
        }
    }

    @Test
    public void jsonRequestWithNullParamsSendsNoBody() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, "{}").respond(200, "[]");

        manager.makeJSONRequest(RequestMethod.POST, builder(), (Object) null, Reply.class);
        manager.makeJSONRequest(RequestMethod.POST, builder(), (Object) null, listOfReplies);

        http.request(0).assertNoBody();
        http.request(1).assertNoBody();
        assertNull("a request without a body has no content type", http.request(0).header("Content-Type"));
    }

    @Test
    public void getWithBodyIsRejectedBeforeSending() {
        final TestManager manager = manager();

        RuntimeException error = http.expectThrows(RuntimeException.class,
                () -> manager.makeRequest(RequestMethod.GET, builder(), "body", Reply.class));

        assertEquals("Method does not support body!", error.getMessage());
        http.assertNoRequests();
        assertEquals(0, http.closeCount());
    }

    @Test
    public void missingResultTypeReturnsNull() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");

        assertNull(manager.makeRequest(RequestMethod.GET, builder(), "", (Class<Object>) null));
    }

    // ------------------------------------------------------------------ errors

    @Test
    public void errorStatusBecomesApiExceptionWithTheStatusCode() {
        final TestManager manager = manager();
        http.respondWithFixture(400, "error_400.json");
        final URIBuilder builder = builder().setParameter("route_id", "R1");

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder, "", Reply.class));

        assertTrue(error.getMessage(), error.getMessage().startsWith("Invalid status code 400 for GET "
                + "https://api.route4me.com" + PATH));
        assertEquals(400, error.getStatusCode());
        assertEquals("GET", error.getMethod());
        assertFalse("the message has no query string: " + error.getMessage(), error.getMessage().contains("route_id"));
        assertTrue(error.getUrl(), error.getUrl().contains("route_id=R1"));
        assertTrue(error.getUrl(), error.getUrl().contains("api_key=" + Sanitizer.REDACTED));
        assertEquals(0, http.closeCount());
    }

    @Test
    public void errorStatusExposesTheV4ErrorsAndTheFirstOneInTheMessage() {
        final TestManager manager = manager();
        http.respond(400, json("{'errors':['Route not found','Second problem'],'timestamp':1}"));

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals(Arrays.asList("Route not found", "Second problem"), error.getErrors());
        assertTrue(error.getMessage(), error.getMessage().endsWith(": Route not found"));
        assertFalse(error.getMessage(), error.getMessage().contains("Second problem"));
        assertEquals(json("{'errors':['Route not found','Second problem'],'timestamp':1}"), error.getResponseBody());
        assertNull(error.getCode());
        assertTrue(error.getMessages().isEmpty());
    }

    @Test
    public void errorStatusExposesTheV5CodeAndMessages() {
        final TestManager manager = manager();
        http.respond(422, json("{'status':false,'code':422,'exit_code':0,"
                + "'messages':{'vehicle_alias':['The alias is required.'],'vehicle_make':['Unknown make.']}}"));

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.POST, builder(), "{}", Reply.class));

        assertEquals(422, error.getStatusCode());
        assertEquals(Integer.valueOf(422), error.getCode());
        assertEquals(Collections.singletonList("The alias is required."), error.getMessages().get("vehicle_alias"));
        assertEquals(Collections.singletonList("Unknown make."), error.getMessages().get("vehicle_make"));
        assertTrue(error.getErrors().isEmpty());
        assertTrue(error.getMessage(), error.getMessage().startsWith("Invalid status code 422 for POST "));
        assertTrue(error.getMessage(), error.getMessage().endsWith(": The alias is required."));
    }

    @Test
    public void serverErrorBecomesApiException() {
        final TestManager manager = manager();
        http.respond(503, json("{'errors':['unavailable']}"));

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.POST, builder(), "{}", Reply.class));

        assertTrue(error.getMessage(), error.getMessage().startsWith("Invalid status code 503"));
        assertEquals(503, error.getStatusCode());
    }

    @Test
    public void exceptionUrlHidesCredentialParametersByName() {
        final TestManager manager = manager();
        http.respond(403, json("{'status':false,'error':'Forbidden'}"));
        final URIBuilder target = wh("/modules/api/v5.0/vehicles")
                .addParameter("organization_api_key", "org-credential-1234")
                .addParameter("page", "2");

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, target, "", Reply.class));

        assertEquals("https://wh.route4me.com/modules/api/v5.0/vehicles?organization_api_key=REDACTED&page=2",
                error.getUrl());
        assertFalse(error.toString().contains("org-credential-1234"));
    }

    @Test
    public void errorMessageNeverShowsTheRawBody() {
        final TestManager manager = manager();
        StringBuilder body = new StringBuilder("<html><body>");
        for (int i = 0; i < 500; i++) {
            body.append("Bad gateway ");
        }
        body.append("</body></html>");
        http.respond(502, body.toString(), "text/html");

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals("Invalid status code 502 for GET https://api.route4me.com" + PATH, error.getMessage());
        assertEquals(APIException.MAX_BODY_LENGTH, error.getResponseBody().length());
        assertTrue(error.getResponseBody().startsWith("<html><body>Bad gateway"));
        assertTrue(error.getResponseBody().endsWith("..."));
    }

    @Test
    public void statusesUpTo303AreTreatedAsSuccess() throws Exception {
        final TestManager manager = manager();
        http.respond(303, json("{'route_id':'R1'}")).respond(304, "{}");

        assertEquals("R1", manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class).routeId);
        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));
        assertTrue(error.getMessage().startsWith("Invalid status code 304"));
    }

    @Test
    public void malformedJsonBecomesApiException() {
        final TestManager manager = manager();
        final Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respond(200, "not json at all {").respond(200, "{\"not\": \"a list\"}");

        APIException forClass = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));
        APIException forType = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", listOfReplies));

        assertEquals("Unexpected server response for GET https://api.route4me.com" + PATH
                + " (status 200): the body is not valid JSON for Reply", forClass.getMessage());
        assertTrue(forClass.getCause() instanceof JsonParseException);
        assertEquals("not json at all {", forClass.getResponseBody());
        assertEquals(200, forClass.getStatusCode());
        assertTrue(forType.getMessage(), forType.getMessage().startsWith("Unexpected server response for GET "));
        assertTrue(forType.getMessage(), forType.getMessage().endsWith("java.util.ArrayList<"
                + Reply.class.getName() + ">"));
        assertTrue(forType.getCause() instanceof JsonParseException);
    }

    @Test
    public void errorBodiesHideCredentialMembers() {
        final TestManager manager = manager();
        http.respond(422, json("{'errors':['bad connection'],'connection_token':'TOKEN-9',"
                + "'vendor':{'password':'pw-9'}}")).respond(200, json("{'session_guid':'GUID-7','member_id':"));

        APIException status = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));
        APIException unparsable = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals(json("{'errors':['bad connection'],'connection_token':'REDACTED',"
                + "'vendor':{'password':'REDACTED'}}"), status.getResponseBody());
        assertEquals(Collections.singletonList("bad connection"), status.getErrors());
        assertEquals(json("{'session_guid':'REDACTED','member_id':"), unparsable.getResponseBody());
    }

    @Test
    public void anErrorBodyThatQuotesAUrlKeepsItsErrors() {
        final TestManager manager = manager();
        http.respond(401, json("{'error':'bad key for https://api.route4me.com/x?api_key=OTHER-KEY',"
                + "'errors':['Invalid key'],'status':false}"));

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals(Arrays.asList("Invalid key", "bad key for https://api.route4me.com/x?api_key=REDACTED"),
                error.getErrors());
        assertTrue(error.getMessage(), error.getMessage().endsWith(": Invalid key"));
        assertFalse(error.getResponseBody(), error.getResponseBody().contains("OTHER-KEY"));
    }

    @Test
    public void closingTheManagerDuringARequestGivesAnApiException() throws Exception {
        final TestManager manager = manager();
        http.answerNextRequest(request -> {
            manager.close();
            throw new IllegalStateException("Connection pool shut down");
        });

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals("GET https://api.route4me.com" + PATH + " failed: the manager was closed while the request ran",
                error.getMessage());
        assertTrue(error.getCause().getCause() instanceof IllegalStateException);
        assertEquals("close() closed the client", 1, http.closeCount());
    }

    @Test
    public void closingTheManagerWhileTheReplyIsReadGivesTheSameReason() throws Exception {
        final TestManager manager = manager();
        final CloseableHttpResponse reply = Mockito.mock(CloseableHttpResponse.class);
        Mockito.when(reply.getStatusLine()).thenReturn(new BasicStatusLine(HttpVersion.HTTP_1_1, 200, "OK"));
        // The pool shutdown of close() closes the socket that the body is read from.
        Mockito.when(reply.getEntity()).thenReturn(new InputStreamEntity(new InputStream() {
            @Override
            public int read() throws IOException {
                manager.close();
                throw new SocketException("Socket closed");
            }
        }));
        http.answerNextRequest(request -> reply);

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals("GET https://api.route4me.com" + PATH + " failed: the manager was closed while the request ran",
                error.getMessage());
        assertTrue(error.getCause().getCause() instanceof SocketException);
    }

    @Test
    public void anUncheckedClientFailureGivesAnApiException() throws Exception {
        final TestManager manager = manager();
        http.answerNextRequest(request -> {
            throw new IllegalStateException("Connection is still allocated");
        });

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertTrue(error.getMessage(), error.getMessage().endsWith(" failed: Connection is still allocated"));
        assertTrue(error.getCause().getCause() instanceof IllegalStateException);
    }

    @Test
    public void networkFailureBecomesApiException() {
        final TestManager manager = manager();
        http.failNextRequest(new IOException("connection timed out"));

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals("GET https://api.route4me.com" + PATH + " failed: connection timed out", error.getMessage());
        assertEquals(0, error.getStatusCode());
        assertNull(error.getResponseBody());
    }

    @Test
    public void networkFailureKeepsTheCause() {
        final TestManager manager = manager();
        IOException cause = new IOException("connection timed out");
        http.failNextRequest(cause);

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertSame(cause, error.getCause());
    }

    @Test
    public void networkFailureMessageHasNoLineBreaks() {
        final TestManager manager = manager();
        http.failNextRequest(new IOException("first line\r\nINFO forged log line"));

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertFalse(error.getMessage(), error.getMessage().contains("\n") || error.getMessage().contains("\r"));
    }

    @Test
    public void closeFailureDoesNotSwallowTheApiException() {
        final TestManager manager = manager();
        http.failOnClose(new IOException("close failed")).respond(400, json("{'errors':['bad request']}"));

        http.expectApiException(() -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));
    }

    @Test
    public void closeFailureDoesNotDiscardTheResult() throws Exception {
        TestManager manager = manager();
        http.failOnClose(new IOException("close failed")).respond(200, json("{'route_id':'R1'}"));

        Reply reply = manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        assertNotNull("the result is kept although close() failed", reply);
        assertEquals("R1", reply.routeId);
    }

    @Test
    public void responseWithoutBodyIsNotAnError() throws Exception {
        TestManager manager = manager();
        http.respondWithoutBody(204);

        String result = manager.makeRequest(RequestMethod.DELETE, builder(), "", String.class);

        assertEquals("a 204 reads as an empty text, not null", "", result);
    }

    @Test
    public void textResponseKeepsLineBreaks() throws Exception {
        TestManager manager = manager();
        http.respond(200, "id,name\n1,Depot\n", "text/csv");

        assertEquals("id,name\n1,Depot\n", manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
    }

    @Test
    public void textResponseKeepsWindowsLineBreaks() throws Exception {
        TestManager manager = manager();
        http.respond(200, "id,name\r\n1,Depot\r\n", "text/csv");

        assertEquals("id,name\r\n1,Depot\r\n", manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
    }

    @Test
    public void responseWithoutBodyParsesToNull() throws Exception {
        TestManager manager = manager();
        Type listOfReplies = new TypeToken<ArrayList<Reply>>() {
        }.getType();
        http.respondWithoutBody(204).respondWithoutBody(204);

        assertNull(manager.makeRequest(RequestMethod.DELETE, builder(), "", Reply.class));
        assertNull(manager.makeRequest(RequestMethod.DELETE, builder(), "", listOfReplies));
    }

    @Test
    public void errorWithoutBodyBecomesApiException() {
        final TestManager manager = manager();
        http.respondWithoutBody(404);

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertTrue(error.getMessage(), error.getMessage().startsWith("Invalid status code 404"));
    }

    @Test
    public void bodyWithoutCharsetIsReadAsUtf8() throws Exception {
        TestManager manager = manager();
        http.respondWithBytes(200, "Caf\u00e9 \u00fc \u2713".getBytes(StandardCharsets.UTF_8), "text/plain");

        assertEquals("Caf\u00e9 \u00fc \u2713", manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
    }

    @Test
    public void declaredCharsetIsHonoured() throws Exception {
        TestManager manager = manager();
        http.respondWithBytes(200, "Caf\u00e9".getBytes(StandardCharsets.ISO_8859_1), "text/plain; charset=ISO-8859-1")
                .respondWithBytes(200, "Caf\u00e9".getBytes(StandardCharsets.UTF_8),
                        "text/plain; charset=no-such-charset");

        assertEquals("Caf\u00e9", manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
        assertEquals("an unknown charset falls back to UTF-8",
                "Caf\u00e9", manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
    }

    @Test
    public void illegalCharsetNameFallsBackToUtf8() throws Exception {
        TestManager manager = manager();
        http.respondWithBytes(200, "Caf\u00e9".getBytes(StandardCharsets.UTF_8), "text/plain; charset=bad name!");

        assertEquals("Caf\u00e9", manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
    }

    @Test
    public void byteArrayResponseIsReturnedUnchanged() throws Exception {
        TestManager manager = manager();
        // The start of an .xls file: not valid UTF-8, so a text round trip would change it.
        byte[] xls = {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1, 0x00};
        http.respondWithBytes(200, xls, "application/vnd.ms-excel")
                .respondWithoutBody(200);

        assertArrayEquals(xls, manager.makeRequest(RequestMethod.GET, builder(), "", byte[].class));
        assertArrayEquals(new byte[0], manager.makeRequest(RequestMethod.GET, builder(), "", byte[].class));
    }

    /** Answers the next request with a 200 whose body is a stream, which records whether it was closed. */
    private boolean[] respondWithStream(byte[] body, long declaredLength) {
        return respondWithStream(200, body, declaredLength);
    }

    /** Answers the next request with a status and a body that is a stream, which records whether it was closed. */
    private boolean[] respondWithStream(int status, byte[] body, long declaredLength) {
        final boolean[] closed = new boolean[1];
        final CloseableHttpResponse reply = Mockito.mock(CloseableHttpResponse.class);
        Mockito.when(reply.getStatusLine()).thenReturn(new BasicStatusLine(HttpVersion.HTTP_1_1, status, null));
        Mockito.when(reply.getEntity()).thenReturn(new InputStreamEntity(new ByteArrayInputStream(body) {
            @Override
            public void close() {
                closed[0] = true;
            }
        }, declaredLength));
        http.answerNextRequest(request -> reply);
        return closed;
    }

    @Test
    public void theMaxResponseSizeDefaultsToTheLargestArrayAndRefusesOtherValues() {
        final TestManager manager = new TestManager(MockHttp.API_KEY);

        assertEquals(Integer.MAX_VALUE - 8, Manager.DEFAULT_MAX_RESPONSE_SIZE);
        assertEquals(Manager.DEFAULT_MAX_RESPONSE_SIZE, manager.getMaxResponseSize());
        http.expectThrows(IllegalArgumentException.class, () -> manager.setMaxResponseSize(-1));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.setMaxResponseSize(Manager.DEFAULT_MAX_RESPONSE_SIZE + 1));
        assertEquals(Manager.DEFAULT_MAX_RESPONSE_SIZE, manager.getMaxResponseSize());
        manager.setMaxResponseSize(0);
        assertEquals(0, manager.getMaxResponseSize());
    }

    @Test
    public void aReplyThatDeclaresMoreThanTheMaxResponseSizeFailsBeforeItIsRead() throws Exception {
        final TestManager manager = manager();
        manager.setMaxResponseSize(4);
        http.respondWithBytes(200, new byte[] {1, 2, 3, 4}, "application/octet-stream")
                .respondWithBytes(200, new byte[] {1, 2, 3, 4, 5}, "application/octet-stream");

        assertArrayEquals(new byte[] {1, 2, 3, 4}, manager.makeRequest(RequestMethod.GET, builder(), "", byte[].class));
        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", byte[].class));

        assertEquals("GET https://api.route4me.com" + PATH + " failed: The response declares 5 bytes, more than the"
                + " maximum response size of 4 bytes; see Manager.setMaxResponseSize", error.getMessage());
        assertEquals(0, error.getStatusCode());
    }

    @Test
    public void aReplyOfUnknownLengthOverTheMaxResponseSizeFailsWhileItIsRead() throws Exception {
        final TestManager manager = manager();
        manager.setMaxResponseSize(4);
        boolean[] within = respondWithStream("abcd".getBytes(StandardCharsets.UTF_8), -1);
        boolean[] over = respondWithStream("abcde".getBytes(StandardCharsets.UTF_8), -1);
        // A Content-Length that understates the body does not get past the count either.
        boolean[] understated = respondWithStream("abcde".getBytes(StandardCharsets.UTF_8), 2);

        assertEquals("abcd", manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", String.class));
        APIException understatedError = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", byte[].class));

        String reason = "The response is larger than the maximum response size of 4 bytes;"
                + " see Manager.setMaxResponseSize";
        assertTrue(error.getMessage(), error.getMessage().endsWith(" failed: " + reason));
        assertTrue(understatedError.getMessage(), understatedError.getMessage().endsWith(" failed: " + reason));
        assertTrue("a body read to its end is closed", within[0]);
        assertFalse("closing would read the rest of the body; the response close drops the connection", over[0]);
        assertFalse(understated[0]);
    }

    /** Regression: an error reply over the max response size lost its status, so the exception had status 0. */
    @Test
    public void anErrorReplyOverTheMaxResponseSizeKeepsItsStatusWithoutItsBody() throws Exception {
        final TestManager manager = manager();
        manager.setMaxResponseSize(4);
        // A proxy's HTML error page, with a Content-Length, and a body of unknown length.
        http.respond(404, "<html><body>Not Found</body></html>", "text/html");
        boolean[] streamed = respondWithStream(503, "{\"errors\":[\"Down\"]}".getBytes(StandardCharsets.UTF_8), -1);
        http.respond(500, "{}");

        APIException declared = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));
        APIException unknown = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));
        APIException within = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertEquals("Invalid status code 404 for GET https://api.route4me.com" + PATH, declared.getMessage());
        assertEquals(404, declared.getStatusCode());
        assertNull(declared.getResponseBody());
        assertEquals(503, unknown.getStatusCode());
        assertNull(unknown.getResponseBody());
        assertTrue(unknown.getErrors().isEmpty());
        assertFalse("closing would read the rest of the body; the response close drops the connection", streamed[0]);
        assertEquals("a body within the limit is kept", 500, within.getStatusCode());
        assertEquals("{}", within.getResponseBody());
    }

    @Test
    public void aZeroMaxResponseSizeTakesOnlyEmptyReplies() throws Exception {
        final TestManager manager = manager();
        manager.setMaxResponseSize(0);
        http.respondWithoutBody(204).respond(200, "{}");

        assertNull(manager.makeRequest(RequestMethod.DELETE, builder(), "", Reply.class));
        http.expectApiException(() -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));
    }

    @Test
    public void aFailureToCloseTheBodyAfterAReadFailureIsKeptAsSuppressed() throws Exception {
        final TestManager manager = manager();
        final CloseableHttpResponse reply = Mockito.mock(CloseableHttpResponse.class);
        Mockito.when(reply.getStatusLine()).thenReturn(new BasicStatusLine(HttpVersion.HTTP_1_1, 200, "OK"));
        Mockito.when(reply.getEntity()).thenReturn(new InputStreamEntity(new InputStream() {
            @Override
            public int read() throws IOException {
                throw new SocketException("Connection reset");
            }

            @Override
            public void close() throws IOException {
                throw new IOException("close failed");
            }
        }));
        http.answerNextRequest(request -> reply);

        APIException error = http.expectApiException(
                () -> manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class));

        assertTrue(error.getMessage(), error.getMessage().endsWith(" failed: Connection reset"));
        Throwable cause = error.getCause();
        assertEquals(1, cause.getSuppressed().length);
        assertEquals("close failed", cause.getSuppressed()[0].getMessage());
    }

    // ------------------------------------------------------------------ background jobs

    /** The V5 bulk endpoint the job tests post to. */
    private static final String JOB_PATH = "/modules/api/v5.0/vehicles/bulk/activate";
    /** A job status URL, as the API puts it in the {@code Location} header. */
    private static final String JOB_STATUS_URL =
            "https://wh.route4me.com/modules/api/v5.0/vehicles/job-tracker/status/C0FFEE0000000000000000000000000A";

    @Test
    public void jobRequestReturnsTheStatusHeadersAndBody() throws Exception {
        TestManager manager = manager();
        http.respondWithHeaders(202, null, "X-Job-Id", "JOB-1", "Location", JOB_STATUS_URL)
                .respondWithHeaders(202, "{}", "location", JOB_STATUS_URL)
                .respondWithHeaders(200, json("{'status':true}"));

        AsyncJob byHeader = manager.makeJobRequest(RequestMethod.POST, wh(JOB_PATH), json("{'vehicle_ids':['V1']}"));
        AsyncJob byLocation = manager.makeJobRequest(RequestMethod.POST, wh(JOB_PATH), "");
        AsyncJob done = manager.makeJobRequest(RequestMethod.POST, wh(JOB_PATH), (HttpEntity) null);

        http.request(0).assertEndpoint("POST", "wh.route4me.com", JOB_PATH).assertContentType("application/json")
                .assertJson("vehicle_ids[0]", "V1");
        http.request(1).assertNoBody();
        http.request(2).assertNoBody();
        assertEquals(202, byHeader.getStatusCode());
        assertEquals("JOB-1", byHeader.getJobId());
        assertEquals(JOB_STATUS_URL, byHeader.getLocation());
        assertEquals("", byHeader.getBody());
        assertEquals("C0FFEE0000000000000000000000000A", byLocation.getJobId());
        assertEquals("{}", byLocation.getBody());
        assertEquals(200, done.getStatusCode());
        assertNull(done.getJobId());
        assertEquals(json("{'status':true}"), done.getBody());
    }

    @Test
    public void jobRequestWithANullStringBodySendsNoBody() throws Exception {
        TestManager manager = manager();
        http.respondWithHeaders(202, null, "X-Job-Id", "JOB-2");

        AsyncJob job = manager.makeJobRequest(RequestMethod.POST, wh(JOB_PATH), (String) null);

        http.request().assertNoBody();
        assertEquals("JOB-2", job.getJobId());
    }

    @Test
    public void jobRequestToTheV5ApiSendsTheBearerTokenAndNoApiKey() throws Exception {
        TestManager manager = manager();
        http.respondWithHeaders(202, null, "X-Job-Id", "JOB-1");

        manager.makeJobRequest(RequestMethod.POST, wh(JOB_PATH), "{}");

        http.request().assertApiKeyAsBearer().assertNoQuery("api_key")
                .assertHeader("Accept", "application/json, */*;q=0.8")
                .assertHeader("User-Agent", "Route4Me Java SDK");
    }

    @Test
    public void jobRequestToTheV4ApiKeepsTheKeyInTheQuery() throws Exception {
        TestManager manager = http.install(new TestManager(MockHttp.API_KEY, true));
        http.respondWithHeaders(202, null, "Location", JOB_STATUS_URL);

        AsyncJob job = manager.makeJobRequest(RequestMethod.PUT, builder(), "{}");

        http.request().assertApiKeyInQuery().assertQuery("redirect", "0");
        assertFalse(http.request().getRequestConfig().isRedirectsEnabled());
        assertEquals("C0FFEE0000000000000000000000000A", job.getJobId());
    }

    @Test
    public void jobRequestWithAnErrorStatusThrowsApiException() {
        final TestManager manager = manager();
        http.respondWithHeaders(422, json("{'status':false,'messages':{'vehicle_ids':['Required.']}}"),
                "X-Job-Id", "JOB-1");

        APIException error = http.expectApiException(
                () -> manager.makeJobRequest(RequestMethod.POST, wh(JOB_PATH), "{}"));

        assertEquals(422, error.getStatusCode());
        assertEquals(Collections.singletonList("Required."), error.getMessages().get("vehicle_ids"));
        assertTrue(error.getMessage(), error.getMessage().startsWith("Invalid status code 422 for POST "
                + "https://wh.route4me.com" + JOB_PATH));
    }

    @Test
    public void jobRequestNetworkFailureThrowsApiException() {
        final TestManager manager = manager();
        http.failNextRequest(new IOException("connection reset"));

        APIException error = http.expectApiException(
                () -> manager.makeJobRequest(RequestMethod.POST, wh(JOB_PATH), "{}"));

        assertEquals("POST https://wh.route4me.com" + JOB_PATH + " failed: connection reset", error.getMessage());
    }

    // ------------------------------------------------------------------ client life cycle

    @Test
    public void everyRequestCarriesTheDefaultTimeouts() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        RequestConfig config = http.request().getRequestConfig();
        assertEquals(Manager.DEFAULT_CONNECT_TIMEOUT_MS, config.getConnectTimeout());
        assertEquals(Manager.DEFAULT_SOCKET_TIMEOUT_MS, config.getSocketTimeout());
        assertEquals(Manager.DEFAULT_CONNECTION_REQUEST_TIMEOUT_MS, config.getConnectionRequestTimeout());
        assertEquals(6050, Manager.DEFAULT_CONNECT_TIMEOUT_MS);
        assertEquals(30000, Manager.DEFAULT_SOCKET_TIMEOUT_MS);
        assertEquals(6050, Manager.DEFAULT_CONNECTION_REQUEST_TIMEOUT_MS);
        assertTrue("redirects are followed unless disabled", config.isRedirectsEnabled());
        assertNull(config.getProxy());
    }

    @Test
    public void changedTimeoutsApplyToLaterRequests() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}");
        manager.setConnectTimeout(1000);
        manager.setSocketTimeout(2000);
        manager.setConnectionRequestTimeout(0);

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        RequestConfig config = http.request().getRequestConfig();
        assertEquals(1000, config.getConnectTimeout());
        assertEquals(2000, config.getSocketTimeout());
        assertEquals(0, config.getConnectionRequestTimeout());
        assertEquals(1000, manager.getConnectTimeout());
        assertEquals(2000, manager.getSocketTimeout());
        assertEquals(0, manager.getConnectionRequestTimeout());
    }

    @Test
    public void negativeTimeoutsAreRejected() {
        final TestManager manager = new TestManager(MockHttp.API_KEY);

        http.expectThrows(IllegalArgumentException.class, () -> manager.setConnectTimeout(-1));
        http.expectThrows(IllegalArgumentException.class, () -> manager.setSocketTimeout(-1));
        http.expectThrows(IllegalArgumentException.class, () -> manager.setConnectionRequestTimeout(-1));
        assertEquals(Manager.DEFAULT_CONNECT_TIMEOUT_MS, manager.getConnectTimeout());
    }

    @Test
    public void disabledRedirectsAreAlsoOffInTheRequestConfig() throws Exception {
        TestManager manager = http.install(new TestManager(MockHttp.API_KEY, true));
        http.respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);

        assertFalse(http.request().getRequestConfig().isRedirectsEnabled());
    }

    @Test
    public void requestsShareOneClientThatCloseReleases() throws Exception {
        TestManager manager = manager();
        http.respond(200, "{}").respond(200, "{}");

        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);
        manager.makeRequest(RequestMethod.GET, builder(), "", Reply.class);
        assertEquals(0, http.closeCount());

        manager.close();
        manager.close();
        assertEquals("close() closes the client once", 1, http.closeCount());
    }

    @Test
    public void closePropagatesTheCloseFailure() throws Exception {
        final TestManager manager = manager();
        http.failOnClose(new IOException("close failed"));

        IOException error = http.expectThrows(IOException.class, manager::close);

        assertEquals("close failed", error.getMessage());
    }

    @Test
    public void defaultClientIsCreatedOnceAndAgainAfterClose() throws Exception {
        TestManager manager = new TestManager(MockHttp.API_KEY);
        try {
            CloseableHttpClient first = manager.httpClient();
            assertSame(first, manager.httpClient());
            manager.close();
            CloseableHttpClient second = manager.httpClient();
            assertNotSame(first, second);
        } finally {
            manager.close();
        }
        manager.close();
    }

    @Test
    public void connectionPoolGrowsToTheConnectionsAManagerNeeds() throws Exception {
        TestManager manager = new TestManager(MockHttp.API_KEY);
        try {
            manager.httpClient();
            assertEquals(10, manager.maxConnections());
            assertEquals(10, manager.connectionPool().getDefaultMaxPerRoute());
            assertEquals(10, manager.connectionPool().getMaxTotal());

            manager.ensureMaxConnections(25);
            manager.ensureMaxConnections(5);

            assertEquals("the pool never shrinks", 25, manager.maxConnections());
            assertEquals("the live pool grows", 25, manager.connectionPool().getDefaultMaxPerRoute());
            assertEquals(25, manager.connectionPool().getMaxTotal());
            manager.close();
            manager.httpClient();
            assertEquals("a new client keeps the size", 25, manager.connectionPool().getDefaultMaxPerRoute());
        } finally {
            manager.close();
        }
        assertNull("a closed manager has no pool", manager.connectionPool());
    }

    @Test
    public void concurrentFirstRequestsGetTheSameClient() throws Exception {
        final TestManager manager = new TestManager(MockHttp.API_KEY);
        final int threads = 8;
        final CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<CloseableHttpClient>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return manager.httpClient();
                }));
            }
            start.countDown();
            Set<CloseableHttpClient> clients =
                    Collections.newSetFromMap(new IdentityHashMap<CloseableHttpClient, Boolean>());
            for (Future<CloseableHttpClient> result : results) {
                clients.add(result.get(10, TimeUnit.SECONDS));
            }
            assertEquals(1, clients.size());
        } finally {
            pool.shutdownNow();
            manager.close();
        }
    }

    @Test
    public void theDefaultClientRefusesRedirectsAwayFromRoute4Me() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        final List<String> seen = new CopyOnWriteArrayList<>();
        server.createContext("/", exchange -> {
            seen.add(exchange.getRequestURI() + " " + exchange.getRequestHeaders().entrySet());
            String target = exchange.getRequestURI().getPath().endsWith("/plain")
                    ? "http://api.route4me.com/api.v4/route.php" : "https://example.com/collect";
            exchange.getResponseHeaders().add("Location", target);
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();
        final TestManager manager = new TestManager(MockHttp.API_KEY);
        try {
            for (String path : Arrays.asList("/foreign", "/plain")) {
                final URIBuilder local = new URIBuilder().setScheme("http")
                        .setHost(server.getAddress().getAddress().getHostAddress())
                        .setPort(server.getAddress().getPort()).setPath(path);

                APIException error = http.expectApiException(
                        () -> manager.makeRequest(RequestMethod.GET, local, "", Reply.class));

                Throwable cause = error.getCause();
                while (cause != null && !(cause instanceof RedirectException)) {
                    cause = cause.getCause();
                }
                assertTrue("expected a RedirectException in " + error, cause != null);
                assertTrue(cause.getMessage(), cause.getMessage().startsWith("Refused to follow a redirect to "));
            }
            // The first request went over plain http to a host that is not Route4Me: it carried no key.
            assertEquals("each path was requested once, and no redirect was followed", 2, seen.size());
            for (int i = 0; i < seen.size(); i++) {
                String request = seen.get(i);
                assertFalse("request " + i + " carried the API key", request.contains(MockHttp.API_KEY));
                assertFalse("request " + i + " carried an api_key parameter", request.contains("api_key"));
                assertFalse("request " + i + " carried an Authorization header",
                        request.toLowerCase(Locale.ROOT).contains("authorization"));
            }
        } finally {
            server.stop(0);
            manager.close();
        }
    }
}
