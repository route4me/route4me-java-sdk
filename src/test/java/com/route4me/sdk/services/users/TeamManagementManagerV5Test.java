package com.route4me.sdk.services.users;

import com.google.gson.JsonParser;
import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

/**
 * Unit tests for {@link TeamManagementManagerV5}: team members on the V5 API.
 */
public class TeamManagementManagerV5Test {

    private static final String HOST = "wh.route4me.com";
    private static final String USERS_EP = "/modules/api/v5.0/team/users";
    private static final String BULK_INSERT_EP = "/modules/api/v5.0/team/bulk-insert";
    private static final String JOB_ID = "C0FFEE0000000000000000000000000E";
    private static final String JOB_STATUS_URL = "https://" + HOST + "/modules/api/v5.0/team/job-tracker/status/"
            + JOB_ID;
    private static final String MEMBER = json("{'member_id':1002,'member_email':'driver@example.com',"
            + "'member_type':'SUB_ACCOUNT_DRIVER','member_first_name':'Sam','member_last_name':'Driver',"
            + "'custom_data':{'shift':'am'}}");

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private TeamManagementManagerV5 manager() {
        return http.install(new TeamManagementManagerV5(MockHttp.API_KEY));
    }

    /** Builds a sample team member request with fake data. */
    private static TeamMemberRequest member() {
        TeamMemberRequest request = new TeamMemberRequest();
        request.setMemberEmail("driver@example.com");
        request.setMemberFirstName("Sam");
        request.setMemberLastName("Driver");
        request.setMemberType("SUB_ACCOUNT_DRIVER");
        request.setOwnerMemberId(1001L);
        request.setCustomData(Collections.singletonMap("shift", "am"));
        return request;
    }

    @Test
    public void listGetCreateAndDeleteTeamMembers() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, "[" + MEMBER + "]").respond(200, MEMBER).respond(200, MEMBER).respond(200, MEMBER);

        TeamMember[] members = manager.getTeamMembers();
        TeamMember fetched = manager.getTeamMemberById(1002L);
        manager.createTeamMember(member());
        manager.deleteTeamMember(1002L);

        http.request(0).assertEndpoint("GET", HOST, USERS_EP).assertApiKeyAsBearer().assertNoBody();
        http.request(1).assertEndpoint("GET", HOST, USERS_EP + "/1002");
        http.request(2).assertEndpoint("POST", HOST, USERS_EP)
                .assertJson("member_email", "driver@example.com")
                .assertJson("member_type", "SUB_ACCOUNT_DRIVER")
                .assertJson("custom_data.shift", "am")
                .assertJson("OWNER_MEMBER_ID", 1001)
                .assertJsonLacks("member_password", "new_password");
        http.request(3).assertEndpoint("DELETE", HOST, USERS_EP + "/1002").assertNoBody();
        assertEquals("Sam", members[0].getMemberFirstName());
        assertEquals("am", fetched.getCustomData().get("shift"));
    }

    @Test
    public void getTeamMembersSendsTheFiltersWithBrackets() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respondToAll(200, "[" + MEMBER + "]");
        TeamUsersQuery query = new TeamUsersQuery().setQuery("driver@example.com").setDriversOnly(true)
                .setOptimizationProblemId("OPT-1")
                .setOrderBy(Collections.singletonList(Arrays.asList("member_first_name", "asc")))
                .setFacilityIds(Arrays.asList("FAC-1", "FAC-2"));

        TeamMember[] members = manager.getTeamMembers(query);
        manager.getTeamMembers((TeamUsersQuery) null);

        http.request(0).assertEndpoint("GET", HOST, USERS_EP).assertApiKeyAsBearer().assertNoBody()
                .assertQuery("query", "driver@example.com")
                .assertQuery("drivers_only", "1")
                .assertQuery("optimization_problem_id", "OPT-1")
                .assertQueryValues("order_by[0][]", "member_first_name", "asc")
                .assertQueryValues("facility_ids[]", "FAC-1", "FAC-2")
                .assertNoQuery("facility_ids");
        http.request(1).assertEndpoint("GET", HOST, USERS_EP).assertNoQuery("query").assertNoQuery("drivers_only");
        assertEquals(Long.valueOf(1002), members[0].getMemberId());
    }

    @Test
    public void createTeamMemberSendsTheOwnerAndThePasswordAsTheSpecNamesThem() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, MEMBER);
        TeamMemberRequest request = member();
        request.setMemberPassword("example-password");

        manager.createTeamMember(request);

        http.request().assertEndpoint("POST", HOST, USERS_EP)
                .assertJson("OWNER_MEMBER_ID", 1001)
                .assertJson("new_password", "example-password")
                .assertJsonLacks("member_password");
        assertFalse(request.toString().contains("example-password"));
    }

    @Test
    public void createTeamMemberRequiresTheSpecFields() {
        final TeamManagementManagerV5 manager = manager();
        final TeamMemberRequest noOwner = member();
        noOwner.setOwnerMemberId(null);
        final TeamMemberRequest noEmail = member();
        noEmail.setMemberEmail("");
        final TeamMemberRequest noType = member();
        noType.setMemberType(null);
        final TeamMemberRequest noFirstName = member();
        noFirstName.setMemberFirstName(null);
        final TeamMemberRequest noLastName = member();
        noLastName.setMemberLastName(null);

        http.expectThrows(IllegalArgumentException.class, () -> manager.createTeamMember(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createTeamMember(noOwner));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createTeamMember(noEmail));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createTeamMember(noType));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createTeamMember(noFirstName));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createTeamMember(noLastName));
        http.assertNoRequests();
    }

    @Test
    public void bulkCreateTeamMembersPostsUsersAndConflictStrategy() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respondWithHeaders(200, "{}", "Location", JOB_STATUS_URL).respond(200, "{}");

        AsyncJob job = manager.bulkCreateTeamMembers(new TeamMemberRequest[] {member()}, "overwrite");
        AsyncJob noLocation = manager.bulkCreateTeamMembers(new TeamMemberRequest[] {member()}, null);

        http.request(0).assertEndpoint("POST", HOST, BULK_INSERT_EP).assertApiKeyAsBearer()
                .assertJson("users[0].member_email", "driver@example.com")
                .assertJson("users[0].OWNER_MEMBER_ID", 1001)
                .assertJson("conflicts", "overwrite");
        http.request(1).assertJsonLacks("conflicts");
        assertEquals(200, job.getStatusCode());
        assertEquals(JOB_ID, job.getJobId());
        assertEquals(JOB_STATUS_URL, job.getLocation());
        assertEquals("{}", job.getBody());
        assertNull(noLocation.getJobId());
    }

    @Test
    public void bulkCreateTeamMembersAcceptsAnEmptyAcceptedReply() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respondWithHeaders(202, null, "X-Job-Id", JOB_ID, "Location", JOB_STATUS_URL);

        AsyncJob job = manager.bulkCreateTeamMembers(new TeamMemberRequest[] {member()}, "skip");

        http.request().assertEndpoint("POST", HOST, BULK_INSERT_EP);
        assertEquals(202, job.getStatusCode());
        assertEquals(JOB_ID, job.getJobId());
        assertEquals(JOB_STATUS_URL, job.getLocation());
        assertEquals("", job.getBody());
    }

    @Test
    public void bulkCreateTeamMembersRejectsAnEmptyOrTooLargeList() {
        final TeamManagementManagerV5 manager = manager();
        final TeamMemberRequest[] tooMany = new TeamMemberRequest[101];
        Arrays.fill(tooMany, member());

        http.expectThrows(IllegalArgumentException.class, () -> manager.bulkCreateTeamMembers(null, "skip"));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.bulkCreateTeamMembers(new TeamMemberRequest[0], "skip"));
        http.expectThrows(IllegalArgumentException.class, () -> manager.bulkCreateTeamMembers(tooMany, "skip"));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.bulkCreateTeamMembers(new TeamMemberRequest[] {null}, "skip"));
        http.assertNoRequests();
    }

    @Test
    public void bulkCreateTeamMembersRequiresAnOwnerForEachMember() throws Exception {
        final TeamManagementManagerV5 manager = manager();
        final TeamMemberRequest noOwner = member();
        noOwner.setOwnerMemberId(null);
        final TeamMemberRequest emptyEmail = member();
        emptyEmail.setOwnerMemberId(null);
        emptyEmail.setOwnerEmail("");
        TeamMemberRequest byEmail = member();
        byEmail.setOwnerMemberId(null);
        byEmail.setOwnerEmail("owner@example.com");
        http.respondWithHeaders(202, null, "X-Job-Id", JOB_ID);

        http.expectThrows(IllegalArgumentException.class,
                () -> manager.bulkCreateTeamMembers(new TeamMemberRequest[] {member(), noOwner}, "skip"));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.bulkCreateTeamMembers(new TeamMemberRequest[] {emptyEmail}, "skip"));
        http.assertNoRequests();
        manager.bulkCreateTeamMembers(new TeamMemberRequest[] {byEmail}, "skip");

        http.request().assertJson("users[0].owner_email", "owner@example.com")
                .assertJsonLacks("users[0].OWNER_MEMBER_ID");
    }

    @Test
    public void updateTeamMemberPatchesTheChanges() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, MEMBER);

        manager.updateTeamMember(1002L, member());

        http.request().assertEndpoint("PATCH", HOST, USERS_EP + "/1002")
                .assertJson("member_last_name", "Driver")
                .assertJson("member_email", "driver@example.com");
    }

    @Test
    public void updateTeamMemberAddsDriverSkillsThroughTheCustomData() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, MEMBER);
        TeamMemberRequest skills = new TeamMemberRequest();
        skills.setMemberEmail("driver@example.com");
        skills.setCustomData(Collections.singletonMap("driver_skills", "Forklift,Hazmat"));

        manager.updateTeamMember(1002L, skills);

        http.request().assertEndpoint("PATCH", HOST, USERS_EP + "/1002")
                .assertJson("custom_data.driver_skills", "Forklift,Hazmat")
                .assertJsonLacks("member_first_name", "OWNER_MEMBER_ID");
    }

    @Test
    public void addSkillsToDriverPreservesOtherKeysExistingSkillsAndAssignments() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, json("{'member_id':1002,'member_email':'driver@example.com','member_first_name':'Sam',"
                + "'custom_data':{'shift':'am','zone':4,'gate':null,'driver_skills':'Liftgate,Hazmat'},"
                + "'facility_ids':['FAC-1','FAC-2'],'vehicle_ids':['V1'],'optimization_profile_id':'OPT-1'}"));
        http.respond(200, json("{'member_id':1002,'custom_data':{'driver_skills':'Liftgate,Hazmat,Forklift'},"
                + "'facility_ids':['FAC-1','FAC-2'],'vehicle_ids':['V1'],'optimization_profile_id':'OPT-1'}"));
        String expectedBody = json("{'member_email':'driver@example.com',"
                + "'custom_data':{'shift':'am','zone':4,'gate':null,'driver_skills':'Liftgate,Hazmat,Forklift'},"
                + "'facility_ids':['FAC-1','FAC-2'],'vehicle_ids':['V1'],'optimization_profile_id':'OPT-1'}");

        TeamMember updated = manager.addSkillsToDriver(1002L, "driver@example.com",
                new String[] {"hazmat", " Forklift ", "Forklift"});

        assertEquals(2, http.requestCount());
        http.request(0).assertEndpoint("GET", HOST, USERS_EP + "/1002").assertNoBody().assertApiKeyAsBearer();
        assertEquals(JsonParser.parseString(expectedBody),
                http.request(1).assertEndpoint("PATCH", HOST, USERS_EP + "/1002").assertApiKeyAsBearer().jsonBody());
        assertEquals(Long.valueOf(1002), updated.getMemberId());
        assertEquals("Liftgate,Hazmat,Forklift", updated.getCustomData().get("driver_skills"));
        assertEquals(Arrays.asList("FAC-1", "FAC-2"), updated.getFacilityIds());
        assertEquals(Collections.singletonList("V1"), updated.getVehicleIds());
        assertEquals("OPT-1", updated.getOptimizationProfileId());
    }

    @Test
    public void addSkillsKeepsFirstSpellingAndOrderAcrossExistingAndNewSkills() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, json("{'member_email':'driver@example.com','vehicle_ids':[],'custom_data':{},"
                + "'skills':['Towing','hazmat','Forklift','HAZMAT']}")).respondWithoutBody(204);

        manager.addSkillsToDriver(1002L, new String[] {"Hazmat", "Rigging", "Liftgate", "RIGGING", "liftgate"});

        http.request(1).assertEndpoint("PATCH", HOST, USERS_EP + "/1002")
                .assertJson("custom_data.driver_skills", "Towing,hazmat,Forklift,Rigging,Liftgate");
    }

    @Test
    public void addSkillsToDriverUsesTheLookupEmailAndPreservesEmptyAssignments() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, json("{'member_email':'driver@example.com','custom_data':[],"
                + "'facility_ids':[],'vehicle_ids':[],'optimization_profile_id':null}"));
        http.respondWithoutBody(204);

        assertNull(manager.addSkillsToDriver(1002L, new String[] {"Hazmat"}));
        http.request(1).assertEndpoint("PATCH", HOST, USERS_EP + "/1002")
                .assertJson("member_email", "driver@example.com").assertJson("custom_data.driver_skills", "Hazmat")
                .assertJson("optimization_profile_id", null);
        assertEquals(0, http.request(1).json().getAsJsonArray("facility_ids").size());
        assertEquals(0, http.request(1).json().getAsJsonArray("vehicle_ids").size());
    }

    @Test
    public void addSkillsUsesTheListWithoutSendingUnavailableFeatures() throws Exception {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, json("{'member_email':'driver@example.com','vehicle_ids':['V1'],"
                + "'skills':['Liftgate','Install'],'custom_data':{'driver_skills':'Stale','shift':'am'}}"));
        http.respondWithoutBody(204);

        manager.addSkillsToDriver(1002L, new String[] {"Install", "Hazmat"});

        http.request(0).assertEndpoint("GET", HOST, USERS_EP + "/1002");
        http.request(1).assertEndpoint("PATCH", HOST, USERS_EP + "/1002")
                .assertJson("custom_data.driver_skills", "Liftgate,Install,Hazmat")
                .assertJson("custom_data.shift", "am").assertJson("vehicle_ids[0]", "V1")
                .assertJsonLacks("skills", "facility_ids", "optimization_profile_id");
    }

    @Test
    public void addSkillsPreservesEachOptionalAssignmentOnlyWhenReturned() throws Exception {
        TeamManagementManagerV5 manager = manager();
        String base = "{'member_email':'driver@example.com','vehicle_ids':[],'custom_data':{'driver_skills':'Lift'},";
        http.respond(200, json(base + "'facility_ids':['FAC-1']}")).respondWithoutBody(204);
        http.respond(200, json(base + "'optimization_profile_id':null}")).respondWithoutBody(204);

        manager.addSkillsToDriver(1002L, new String[] {"Hazmat"});
        manager.addSkillsToDriver(1002L, new String[] {"Hazmat"});

        http.request(1).assertJson("custom_data.driver_skills", "Lift,Hazmat")
                .assertJson("facility_ids[0]", "FAC-1").assertJsonLacks("optimization_profile_id");
        http.request(3).assertJson("optimization_profile_id", null).assertJsonLacks("facility_ids");
    }

    @Test
    public void addSkillsRejectsACommaInAnExistingSkillBeforePatch() {
        TeamManagementManagerV5 manager = manager();
        http.respond(200, json("{'member_email':'driver@example.com','vehicle_ids':[],"
                + "'custom_data':{'driver_skills':'Lift, heavy'},'skills':['Lift, heavy']}"));
        http.expectApiException(
                () -> manager.addSkillsToDriver(1002L, "driver@example.com", new String[] {"Install"}));
        http.request().assertEndpoint("GET", HOST, USERS_EP + "/1002");
    }

    @Test
    public void addSkillsNeverReplacesAnUnreadableSkillsListWithCommaSeparatedText() {
        TeamManagementManagerV5 manager = manager();
        String[] malformed = {"'text'", "{}", "[42]", "['  ']", "[null]", "[{}]", "[['Lift']]"};
        for (String value : malformed) {
            http.respond(200, json("{'member_email':'driver@example.com','vehicle_ids':[],"
                    + "'custom_data':{'driver_skills':'Lift'},'skills':" + value + "}"));
            http.expectApiException(() -> manager.addSkillsToDriver(1002L, new String[] {"Hazmat"}));
            http.lastRequest().assertMethod("GET");
        }
        assertEquals(malformed.length, http.requestCount());
    }

    @Test
    public void addSkillsDoesNotPatchIfTheLookupFailsOrOmitsAssignments() {
        TeamManagementManagerV5 manager = manager();
        http.respond(403, json("{'error':'Denied'}")).respond(200, MEMBER).respondWithoutBody(204);
        http.respond(200, json("{'member_email':'driver@example.com','vehicle_ids':[]}"));
        for (int i = 0; i < 4; i++) {
            http.expectApiException(() -> manager.addSkillsToDriver(1002L, new String[] {"Hazmat"}));
            http.request(i).assertEndpoint("GET", HOST, USERS_EP + "/1002");
        }
        assertEquals(4, http.requestCount());
    }

    @Test
    public void addSkillsDoesNotOverwriteAChangedEmailOrUnrecognizedSkills() {
        TeamManagementManagerV5 manager = manager();
        String assignments = "'facility_ids':[],'vehicle_ids':[],'optimization_profile_id':null";
        http.respond(200, json("{'member_email':'changed@example.com','custom_data':{}," + assignments + "}"));
        http.respond(200, json("{'member_email':'driver@example.com','custom_data':{'driver_skills':['Liftgate']},"
                + assignments + "}"));
        String[] skills = {"Hazmat"};
        http.expectApiException(() -> manager.addSkillsToDriver(1002L, "driver@example.com", skills));
        http.expectApiException(() -> manager.addSkillsToDriver(1002L, skills));
        assertEquals(2, http.requestCount());
        http.request(0).assertMethod("GET");
        http.request(1).assertMethod("GET");
    }

    @Test
    public void updateTeamMemberCanSendAllAssignments() throws Exception {
        TeamManagementManagerV5 manager = manager();
        TeamMemberRequest request = member();
        request.setFacilityIds(Arrays.asList("FAC-1", "FAC-2"));
        request.setVehicleIds(Collections.singletonList("V1"));
        request.setOptimizationProfileId("OPT-1");
        http.respond(200, MEMBER);
        manager.updateTeamMember(1002L, request);
        http.request().assertJson("facility_ids[1]", "FAC-2").assertJson("vehicle_ids[0]", "V1")
                .assertJson("optimization_profile_id", "OPT-1");
    }

    @Test
    public void addSkillsToDriverRequiresEmailAndNamedSkillsBeforeSending() {
        TeamManagementManagerV5 manager = manager();
        String email = "driver@example.com";
        String[] skills = {"Hazmat"};

        http.expectThrows(IllegalArgumentException.class, () -> manager.addSkillsToDriver(1002L, null, skills));
        http.expectThrows(IllegalArgumentException.class, () -> manager.addSkillsToDriver(1002L, "", skills));
        http.expectThrows(IllegalArgumentException.class, () -> manager.addSkillsToDriver(1002L, email, null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.addSkillsToDriver(1002L, email, new String[0]));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.addSkillsToDriver(1002L, email, new String[] {"Hazmat", null}));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.addSkillsToDriver(1002L, email, new String[] {""}));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.addSkillsToDriver(1002L, email, new String[] {"  "}));
        http.expectThrows(IllegalArgumentException.class,
                () -> manager.addSkillsToDriver(1002L, new String[] {"Hazmat,Forklift"}));
        http.assertNoRequests();
    }

    @Test
    public void updateTeamMemberRequiresTheEmail() {
        final TeamManagementManagerV5 manager = manager();
        final TeamMemberRequest noEmail = member();
        noEmail.setMemberEmail(null);

        http.expectThrows(IllegalArgumentException.class, () -> manager.updateTeamMember(1002L, null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateTeamMember(1002L, noEmail));
        http.assertNoRequests();
    }

    @Test
    public void disabledRedirectsAddRedirectZero() throws Exception {
        TeamManagementManagerV5 manager = http.install(new TeamManagementManagerV5(MockHttp.API_KEY, true));
        http.respond(200, "[]");

        manager.getTeamMembers();

        http.request().assertQuery("redirect", "0");
    }

    @Test
    public void errorBecomesApiException() {
        final TeamManagementManagerV5 manager = manager();
        http.respondWithFixture(400, "error_400.json");

        http.expectApiException(() -> manager.getTeamMemberById(1002L));
    }
}
