package com.route4me.sdk.services.users;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.Manager;
import com.route4me.sdk.RequestMethod;
import com.route4me.sdk.exception.APIException;
import org.apache.http.HttpEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Manages the members of the team through the V5 API ({@code https://wh.route4me.com/modules/api/v5.0/team}). */
public class TeamManagementManagerV5 extends Manager {
    private static final String TEAM_USERS_EP = V5_BASE + "/team/users";
    /** The bulk insert route, as C# has it; the spec's {@code /team/users/bulk-insert} answers 405. */
    private static final String TEAM_BULK_INSERT_EP = V5_BASE + "/team/bulk-insert";
    /** The most members one bulk insert takes, as the spec says. */
    private static final int MAX_BULK_MEMBERS = 100;

    /**
     * Creates a manager that sends its requests with an API key.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     */
    public TeamManagementManagerV5(String apiKey) {
        super(apiKey);
    }

    /**
     * Creates a manager that sends its requests with an API key, and may refuse redirects.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     * @param disableRedirects {@code true} to add {@code redirect=0} to every request and not follow redirects
     */
    public TeamManagementManagerV5(String apiKey, boolean disableRedirects) {
        super(apiKey, disableRedirects);
    }

    /**
     * Lists the team members: {@code GET https://wh.route4me.com/modules/api/v5.0/team/users}.
     *
     * @return the members
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public TeamMember[] getTeamMembers() throws APIException {
        return this.makeRequest(RequestMethod.GET, v5Builder(TEAM_USERS_EP), (HttpEntity) null, TeamMember[].class);
    }

    /**
     * Lists the team members that match filters: {@code GET https://wh.route4me.com/modules/api/v5.0/team/users},
     * with the filters as the query ({@code query}, {@code drivers_only}, {@code optimization_problem_id},
     * {@code order_by[i][]} and {@code facility_ids[]}), as the C# SDK ({@code GetTeamMembers}) sends them.
     *
     * @param query the filters; {@code null}, or a field left {@code null}, sends no filter
     * @return the members
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public TeamMember[] getTeamMembers(TeamUsersQuery query) throws APIException {
        return this.makeJSONRequest(RequestMethod.GET, v5Builder(TEAM_USERS_EP), query, TeamMember[].class);
    }

    /**
     * Gets one team member: {@code GET https://wh.route4me.com/modules/api/v5.0/team/users/{userId}}.
     *
     * @param userId the member ID
     * @return the member
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public TeamMember getTeamMemberById(long userId) throws APIException {
        return this.makeRequest(RequestMethod.GET, v5Builder(TEAM_USERS_EP, userId), (HttpEntity) null,
                TeamMember.class);
    }

    /**
     * Creates a team member: {@code POST https://wh.route4me.com/modules/api/v5.0/team/users}, with the request as the
     * JSON body.
     *
     * @param request the member; the spec requires {@code member_first_name}, {@code member_last_name},
     *     {@code member_email}, {@code member_type} and {@code OWNER_MEMBER_ID}
     * @return the created member
     * @throws IllegalArgumentException if {@code request} is {@code null} or a required field is missing
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public TeamMember createTeamMember(TeamMemberRequest request) throws APIException {
        requireMember(request);
        require(request.getMemberFirstName(), "member_first_name");
        require(request.getMemberLastName(), "member_last_name");
        require(request.getMemberEmail(), "member_email");
        require(request.getMemberType(), "member_type");
        if (request.getOwnerMemberId() == null) {
            throw new IllegalArgumentException("The member needs OWNER_MEMBER_ID");
        }
        return this.makeRequest(RequestMethod.POST, v5Builder(TEAM_USERS_EP), this.gson.toJson(request),
                TeamMember.class);
    }

    /**
     * Updates a team member: {@code PATCH https://wh.route4me.com/modules/api/v5.0/team/users/{userId}}, with the
     * request as the JSON body. The spec and the C# SDK ({@code UpdateTeamMember}) send {@code PATCH}.
     * The API replaces {@code custom_data} in full and can clear {@code facility_ids}, {@code vehicle_ids}
     * and {@code optimization_profile_id} when omitted. Include the current values to keep them.
     *
     * @param userId the member ID
     * @param request the new values; the spec requires {@code member_email}
     * @return the updated member
     * @throws IllegalArgumentException if {@code request} is {@code null} or has no {@code member_email}
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     * @see #addSkillsToDriver(long, String, String[])
     */
    public TeamMember updateTeamMember(long userId, TeamMemberRequest request) throws APIException {
        requireMember(request);
        require(request.getMemberEmail(), "member_email");
        return this.makeRequest(RequestMethod.PATCH, v5Builder(TEAM_USERS_EP, userId), this.gson.toJson(request),
                TeamMember.class);
    }

    /**
     * Adds skills as in {@link #addSkillsToDriver(long, String[])}, checking the email against the lookup
     * before updating the member.
     *
     * @param userId the driver's member ID
     * @param memberEmail the driver's current email address, required by the update endpoint
     * @param skills the skill names to add, without commas
     * @return the updated member, or {@code null} if the response has no member
     * @throws IllegalArgumentException for a blank email, missing skills or a blank or comma-containing skill
     * @throws APIException if the email differs, the lookup is incomplete, existing skills cannot be
     *     represented as comma-separated names or a request fails
     */
    public TeamMember addSkillsToDriver(long userId, String memberEmail, String[] skills) throws APIException {
        if (memberEmail == null || memberEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("The driver's email is required");
        }
        return mergeDriverSkills(userId, memberEmail, skills);
    }

    /**
     * Reads the member and adds new skills in order. Names are matched without regard to case. The first spelling
     * and position are kept, with existing skills first. The current names come from {@code skills}, falling back
     * to {@code custom_data.driver_skills} when no list is available. A name containing a comma cannot be
     * sent intact in the comma-separated update, so the method stops before PATCH in that case.
     *
     * <p>PATCH replaces custom data and can clear omitted assignments. The update includes all custom data
     * and vehicles, plus facilities and the optimization profile when the lookup returns them. If a key can
     * change facilities but cannot view them, the lookup omits {@code facility_ids} and the update can
     * still clear the driver's facilities. Avoid concurrent changes between requests.
     *
     * @param userId the driver's member ID
     * @param skills the skill names to add, without commas
     * @return the updated member, or {@code null} if the update response has no member
     * @throws IllegalArgumentException if a skill is blank, contains a comma or no skills are given
     * @throws APIException if the lookup is incomplete, the current skills cannot be represented as
     *     comma-separated names or a request fails
     */
    public TeamMember addSkillsToDriver(long userId, String[] skills) throws APIException {
        return mergeDriverSkills(userId, null, skills);
    }

    private TeamMember mergeDriverSkills(long userId, String expectedEmail, String[] skills) throws APIException {
        if (skills == null || skills.length == 0) {
            throw new IllegalArgumentException("Supply at least one driver skill");
        }
        for (String skill : skills) {
            if (!validSkillName(skill)) {
                throw new IllegalArgumentException("Each skill needs a nonblank name without commas");
            }
        }

        // Keep the original JSON types, including nulls and numeric values that a Map<String, String> would lose.
        JsonObject member = this.makeRequest(RequestMethod.GET, v5Builder(TEAM_USERS_EP, userId),
                (HttpEntity) null, JsonObject.class);
        if (member == null || !member.has("custom_data") || !member.has("vehicle_ids")) {
            throw new APIException("Missing custom data or vehicle assignments. No skills were sent.");
        }
        JsonElement email = member.get("member_email");
        if (email == null || !email.isJsonPrimitive() || !email.getAsJsonPrimitive().isString()
                || email.getAsString().trim().isEmpty()
                || (expectedEmail != null && !expectedEmail.equalsIgnoreCase(email.getAsString()))) {
            throw new APIException("Missing or mismatched member email. No skills were sent.");
        }
        JsonObject request = new JsonObject();
        request.add("member_email", email);
        request.add("custom_data", withSkills(member, skills));
        request.add("vehicle_ids", member.get("vehicle_ids"));
        if (member.has("facility_ids")) {
            request.add("facility_ids", member.get("facility_ids"));
        }
        if (member.has("optimization_profile_id")) {
            request.add("optimization_profile_id", member.get("optimization_profile_id"));
        }
        return this.makeRequest(RequestMethod.PATCH, v5Builder(TEAM_USERS_EP, userId), request.toString(),
                TeamMember.class);
    }

    private static boolean validSkillName(String name) {
        return name != null && !name.trim().isEmpty() && name.indexOf(',') < 0
                && name.chars().anyMatch(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c));
    }

    private static JsonObject withSkills(JsonObject member, String[] skills) throws APIException {
        JsonElement data = member.get("custom_data");
        JsonObject custom;
        if (data.isJsonObject()) {
            custom = data.getAsJsonObject();
        } else if (data.isJsonNull() || (data.isJsonArray() && data.getAsJsonArray().size() == 0)) {
            custom = new JsonObject();
        } else {
            throw new APIException("Unexpected custom data. No skills were sent.");
        }
        List<String> names = currentSkills(member.get("skills"), custom.get("driver_skills"));
        for (String skill : skills) {
            names.add(skill.trim());
        }
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.removeIf(name -> !seen.add(name));
        custom.addProperty("driver_skills", String.join(",", names));
        return custom;
    }

    private static List<String> currentSkills(JsonElement list, JsonElement previous) throws APIException {
        List<String> names = new ArrayList<>();
        if (list != null && !list.isJsonNull()) {
            if (!list.isJsonArray()) {
                throw new APIException("Expected a list of driver skills. No skills were sent.");
            }
            for (JsonElement item : list.getAsJsonArray()) {
                if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()
                        || !validSkillName(item.getAsString())) {
                    throw new APIException("An existing skill is invalid or contains a comma. No skills were sent.");
                }
                names.add(item.getAsString());
            }
            return names;
        }
        if (previous != null && !previous.isJsonNull()) {
            if (!previous.isJsonPrimitive() || !previous.getAsJsonPrimitive().isString()) {
                throw new APIException("Expected comma-separated driver skills. No skills were sent.");
            }
            for (String name : previous.getAsString().split(",")) {
                if (!name.trim().isEmpty()) {
                    names.add(name.trim());
                }
            }
        }
        return names;
    }

    /**
     * Deletes a team member: {@code DELETE https://wh.route4me.com/modules/api/v5.0/team/users/{userId}}.
     *
     * @param userId the member ID
     * @return the deleted member
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public TeamMember deleteTeamMember(long userId) throws APIException {
        return this.makeRequest(RequestMethod.DELETE, v5Builder(TEAM_USERS_EP, userId), "", TeamMember.class);
    }

    /**
     * Creates up to 100 team members in one request: {@code POST
     * https://wh.route4me.com/modules/api/v5.0/team/bulk-insert}, with the members and the conflict rule as the
     * JSON body. This is the path the C# SDK uses; the spec's {@code /team/users/bulk-insert} answers 405.
     *
     * <p>The API creates the members in a background job. It answers with an empty object, and with the job's status
     * URL ({@code .../team/job-tracker/status/{job_id}}) in its {@code Location} header, which the returned job
     * holds; list the members with {@link #getTeamMembers()} to see the result.
     *
     * @param members the members, from 1 to 100; each one needs {@code OWNER_MEMBER_ID} or {@code owner_email}
     * @param conflictStrategy what to do with a member whose email address already exists: {@code fail},
     *     {@code overwrite} or {@code skip} ({@code conflicts}); {@code null} leaves it to the API
     * @return the accepted job: its ID, status URL and reply body
     * @throws IllegalArgumentException if {@code members} is {@code null}, empty, holds a {@code null} member, a member
     *     with neither {@code OWNER_MEMBER_ID} nor {@code owner_email}, or more than 100 members; nothing is sent
     * @throws APIException if the request fails or the server answers with an error status
     */
    public AsyncJob bulkCreateTeamMembers(TeamMemberRequest[] members, String conflictStrategy) throws APIException {
        if (members == null || members.length == 0 || members.length > MAX_BULK_MEMBERS) {
            throw new IllegalArgumentException("A bulk insert takes from 1 to " + MAX_BULK_MEMBERS + " members");
        }
        for (TeamMemberRequest member : members) {
            requireMember(member);
            if (member.getOwnerMemberId() == null
                    && (member.getOwnerEmail() == null || member.getOwnerEmail().isEmpty())) {
                throw new IllegalArgumentException("Each member needs OWNER_MEMBER_ID or owner_email");
            }
        }
        BulkMembersRequest request = new BulkMembersRequest();
        request.setUsers(members);
        request.setConflicts(conflictStrategy);
        return this.makeJobRequest(RequestMethod.POST, v5Builder(TEAM_BULK_INSERT_EP), this.gson.toJson(request));
    }

    /** Rejects a {@code null} member before any request is sent. */
    private static void requireMember(TeamMemberRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("The member must not be null");
        }
    }

    /** Rejects a missing or empty required field before any request is sent. */
    private static void require(String value, String field) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("The member needs " + field);
        }
    }
}
