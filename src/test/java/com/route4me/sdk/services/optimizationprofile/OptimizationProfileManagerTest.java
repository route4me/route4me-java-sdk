package com.route4me.sdk.services.optimizationprofile;

import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link OptimizationProfileManager}: optimization profiles and their
 * entities on the V5 API.
 */
public class OptimizationProfileManagerTest {

    private static final String HOST = "wh.route4me.com";
    private static final String PROFILES_EP = "/modules/api/v5.0/optimization-profiles";
    private static final String PROFILE = json("{'optimization_profile_id':'PROF-1','profile_name':'Default',"
            + "'is_default':true,'avoid_tolls':true,'max_stops_count':40,'speed_cap':55.5}");
    private static final String ENTITIES = json("{'items':[{'guid':'G-1','id':'E-1','parts':"
            + "[{'guid':'P-1','data':{'max_stops':40},'config':{'visible':true}}]}]}");

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private OptimizationProfileManager manager() {
        return http.install(new OptimizationProfileManager(MockHttp.API_KEY));
    }

    /** Builds a sample optimization profile create request with fake data. */
    private static OptimizationProfileCreateRequest createRequest() {
        OptimizationProfileCreateRequest request = new OptimizationProfileCreateRequest();
        request.setProfileName("Default");
        request.setIsDefault(true);
        request.setAvoidTolls(true);
        request.setMaxStopsCount(40);
        request.setAvoidanceZonesIds(Collections.singletonList("ZONE-1"));
        request.setOptimizationType("distance");
        return request;
    }

    @Test
    public void getOptimizationProfilesReadsTheDataList() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respond(200, "{\"items\":[" + PROFILE + "]}");

        OptimizationProfilesResponse profiles = manager.getOptimizationProfiles();

        http.request().assertEndpoint("GET", HOST, PROFILES_EP + "/data-list").assertApiKeyAsBearer().assertNoBody();
        assertTrue(http.request().getQueryParameters().isEmpty());
        assertEquals("Default", profiles.getItems().get(0).getProfileName());
        assertEquals(55.5, profiles.getItems().get(0).getSpeedCap(), 0.0);
    }

    @Test
    public void getOptimizationProfileByIdPutsTheIdInThePath() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respond(200, PROFILE);

        OptimizationProfile profile = manager.getOptimizationProfileById("PROF-1");

        http.request().assertEndpoint("GET", HOST, PROFILES_EP + "/PROF-1").assertNoBody();
        assertTrue(profile.getIsDefault());
        assertEquals(Integer.valueOf(40), profile.getMaxStopsCount());
    }

    @Test
    public void createAndUpdateSendTheProfileSettings() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respondToAll(200, PROFILE);

        OptimizationProfile created = manager.createOptimizationProfile(createRequest());
        manager.updateOptimizationProfile("PROF-1", createRequest());

        http.request(0).assertEndpoint("POST", HOST, PROFILES_EP)
                .assertJson("profile_name", "Default")
                .assertJson("is_default", true)
                .assertJson("avoid_tolls", true)
                .assertJson("max_stops_count", 40)
                .assertJson("avoidance_zones_ids[0]", "ZONE-1")
                .assertJson("optimization_type", "distance");
        http.request(1).assertEndpoint("PUT", HOST, PROFILES_EP + "/PROF-1").assertJson("profile_name", "Default");
        assertEquals("PROF-1", created.getOptimizationProfileId());
    }

    @Test
    public void readsProfilesInsideDataOnGetAndCreate() throws Exception {
        OptimizationProfileManager manager = manager();
        String wrapped = "{\"data\":" + PROFILE + "}";
        http.respond(200, wrapped).respond(201, wrapped);

        OptimizationProfile profile = manager.getOptimizationProfileById("PROF-1");
        assertEquals("Default", profile.getProfileName());
        assertTrue(profile.getIsDefault());
        assertEquals(Integer.valueOf(40), profile.getMaxStopsCount());
        assertEquals("PROF-1", manager.createOptimizationProfile(createRequest()).getOptimizationProfileId());
    }

    @Test
    public void handlesMissingAndMalformedProfileData() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respond(200, json("{'data':null}")).respond(200, json("{'data':[]}"));

        assertNull(manager.getOptimizationProfileById("PROF-1"));
        http.expectApiException(() -> manager.getOptimizationProfileById("PROF-1"));
    }

    @Test
    public void readsOtherProfileFieldsWhenBundlingByFieldName() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respond(200, json("{'data':{'optimization_profile_id':'PROF-1','bundling_settings_mode':3,"
                + "'bundling_settings_mode_params':['customer_po'],'max_stops_count':25}}"));

        OptimizationProfile profile = manager.getOptimizationProfileById("PROF-1");

        assertEquals("PROF-1", profile.getOptimizationProfileId());
        assertEquals(Integer.valueOf(3), profile.getBundlingSettingsMode());
        assertNull(profile.getBundlingSettingsModeParams());
        assertEquals(Integer.valueOf(25), profile.getMaxStopsCount());
    }

    @Test
    public void keepsNumericAndQuotedNumericBundlingParameters() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respond(200, json("{'data':{'bundling_settings_mode_params':[7,12]}}"))
                .respond(200, json("{'bundling_settings_mode_params':['7','12']}"))
                .respond(200, json("{'data':{'bundling_settings_mode_params':[]}}"));

        assertEquals(Arrays.asList(7, 12),
                manager.getOptimizationProfileById("PROF-1").getBundlingSettingsModeParams());
        assertEquals(Arrays.asList(7, 12),
                manager.getOptimizationProfileById("PROF-2").getBundlingSettingsModeParams());
        assertTrue(manager.getOptimizationProfileById("PROF-3").getBundlingSettingsModeParams().isEmpty());
    }

    @Test
    public void rejectsAnObjectInTheBundlingParameters() {
        OptimizationProfileManager manager = manager();
        http.respond(200, json("{'data':{'bundling_settings_mode_params':[{}]}}"));

        http.expectApiException(() -> manager.getOptimizationProfileById("PROF-1"));
    }

    @Test
    public void deleteOptimizationProfileSendsDelete() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respond(200, json("{'status':true}"));

        assertTrue(manager.deleteOptimizationProfile("PROF-1"));

        http.request().assertEndpoint("DELETE", HOST, PROFILES_EP + "/PROF-1").assertNoBody();
    }

    @Test
    public void saveAndDeleteEntitiesPostTheItems() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respondToAll(200, ENTITIES);
        OptimizationProfileSaveEntitiesItemPart part = new OptimizationProfileSaveEntitiesItemPart();
        part.setGuid("P-1");
        part.setData(Collections.<String, Object>singletonMap("max_stops", 40));
        OptimizationProfileSaveEntitiesItem item = new OptimizationProfileSaveEntitiesItem();
        item.setGuid("G-1");
        item.setId("E-1");
        item.setParts(Collections.singletonList(part));
        OptimizationProfileSaveEntities save = new OptimizationProfileSaveEntities();
        save.setItems(Collections.singletonList(item));
        OptimizationProfileDeleteEntitiesRequestItem deleteItem = new OptimizationProfileDeleteEntitiesRequestItem();
        deleteItem.setId("E-1");
        OptimizationProfileDeleteEntitiesRequest delete = new OptimizationProfileDeleteEntitiesRequest();
        delete.setItems(Arrays.asList(deleteItem));

        OptimizationProfileSaveEntities saved = manager.saveEntities(save);
        manager.deleteEntities(delete);

        http.request(0).assertEndpoint("POST", HOST, PROFILES_EP + "/save-entities")
                .assertJson("items[0].guid", "G-1")
                .assertJson("items[0].parts[0].data.max_stops", 40);
        http.request(1).assertEndpoint("POST", HOST, PROFILES_EP + "/delete-entities").assertJson("items[0].id", "E-1");
        assertEquals("P-1", saved.getItems().get(0).getParts().get(0).getGuid());
    }

    @Test
    public void getEntitiesAndTemplatePostAsTheSpecSays() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respondToAll(200, ENTITIES);

        OptimizationProfileSaveEntities entities = manager.getEntities("PROF-1", "PROF-2");
        manager.getEntitiesTemplate();

        http.request(0).assertEndpoint("POST", HOST, PROFILES_EP + "/get-entities")
                .assertNoQuery("optimization_profile_id")
                .assertJson("items[0].id", "PROF-1").assertJson("items[1].id", "PROF-2").assertJsonLacks("items[2]");
        http.request(1).assertEndpoint("POST", HOST, PROFILES_EP + "/get-entities-template").assertNoBody();
        assertEquals(Boolean.TRUE, entities.getItems().get(0).getParts().get(0).getConfig().get("visible"));
    }

    @Test
    public void assignOptimizationProfilePostsTheGroupAndTheProfile() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respond(200, json("{'status':true}"));

        OptimizationProfileAssignResponse assigned = manager.assignOptimizationProfile(
                "C0FFEE00000000000000000000000003", "PROF-1");

        http.request().assertEndpoint("POST", HOST, "/modules/api/v5.0/orders/aggregation/assign-optimization-profile")
                .assertApiKeyAsBearer().assertNoQuery("group_id")
                .assertContentType("application/json; charset=UTF-8")
                .assertJson("group_id", "C0FFEE00000000000000000000000003")
                .assertJson("optimization_profile_id", "PROF-1");
        assertTrue(assigned.getStatus());
    }

    @Test
    public void assignOptimizationProfileRequiresBothIds() {
        final OptimizationProfileManager manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.assignOptimizationProfile(null, "PROF-1"));
        http.expectThrows(IllegalArgumentException.class, () -> manager.assignOptimizationProfile("", "PROF-1"));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.assignOptimizationProfile("C0FFEE00000000000000000000000003", null));
        http.assertNoRequests();
    }

    @Test
    public void assignOptimizationProfileAcceptsAnEmptyReply() throws Exception {
        OptimizationProfileManager manager = manager();
        http.respondWithoutBody(204);

        assertNull(manager.assignOptimizationProfile("C0FFEE00000000000000000000000003", "PROF-1"));
    }

    @Test
    public void nullRequestBodiesAreRejectedBeforeSending() {
        final OptimizationProfileManager manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.createOptimizationProfile(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateOptimizationProfile("PROF-1", null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.saveEntities(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.deleteEntities(null));
        http.assertNoRequests();
    }

    @Test
    public void aProfileIdWithASlashIsRefused() throws Exception {
        final OptimizationProfileManager manager = manager();

        http.expectThrows(IllegalArgumentException.class,
                () -> manager.updateOptimizationProfile("../secret", createRequest()));
        http.expectThrows(IllegalArgumentException.class, () -> manager.deleteOptimizationProfile("..\\secret"));
        http.assertNoRequests();

        http.respond(200, PROFILE).respond(200, json("{'status':true}"));
        manager.updateOptimizationProfile("a b", createRequest());
        manager.deleteOptimizationProfile("a?b");

        assertEquals(PROFILES_EP + "/a%20b", http.request(0).getUri().getRawPath());
        assertEquals(PROFILES_EP + "/a%3Fb", http.request(1).getUri().getRawPath());
    }

    @Test
    public void emptyProfileIdsAreRejectedBeforeSending() {
        final OptimizationProfileManager manager = manager();

        for (final String id : Arrays.asList(null, "")) {
            http.expectThrows(IllegalArgumentException.class, () -> manager.getOptimizationProfileById(id));
            http.expectThrows(IllegalArgumentException.class,
                    () -> manager.updateOptimizationProfile(id, createRequest()));
            http.expectThrows(IllegalArgumentException.class, () -> manager.deleteOptimizationProfile(id));
        }
        http.assertNoRequests();
    }

    @Test
    public void disabledRedirectsAddRedirectZero() throws Exception {
        OptimizationProfileManager manager = http.install(new OptimizationProfileManager(MockHttp.API_KEY, true));
        http.respond(200, PROFILE);

        manager.getOptimizationProfileById("PROF-1");

        http.request().assertQuery("redirect", "0");
    }

    @Test
    public void errorBecomesApiException() {
        final OptimizationProfileManager manager = manager();
        http.respondWithFixture(400, "error_400.json");

        http.expectApiException(manager::getOptimizationProfiles);
    }
}
