package com.route4me.sdk.services.optimizationprofile;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.route4me.sdk.Manager;
import com.route4me.sdk.RequestMethod;
import com.route4me.sdk.exception.APIException;
import org.apache.http.HttpEntity;
import org.apache.http.client.utils.URIBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages optimization profiles, saved sets of optimization settings, through the V5 API ({@code
 * https://wh.route4me.com/modules/api/v5.0/optimization-profiles}), and assigns them to groups of orders ({@code
 * https://wh.route4me.com/modules/api/v5.0/orders/aggregation/assign-optimization-profile}).
 */
public class OptimizationProfileManager extends Manager {

    private static final String PROFILES_EP = V5_BASE + "/optimization-profiles";
    private static final String PROFILES_DATA_LIST_EP = PROFILES_EP + "/data-list";
    private static final String PROFILES_SAVE_ENTITIES_EP = PROFILES_EP + "/save-entities";
    private static final String PROFILES_DELETE_ENTITIES_EP = PROFILES_EP + "/delete-entities";
    private static final String PROFILES_GET_ENTITIES_EP = PROFILES_EP + "/get-entities";
    private static final String PROFILES_GET_ENTITIES_TEMPLATE_EP = PROFILES_EP + "/get-entities-template";
    private static final String ASSIGN_TO_ORDERS_GROUP_EP = V5_BASE + "/orders/aggregation/assign-optimization-profile";

    /**
     * Creates a manager that sends its requests with an API key.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     */
    public OptimizationProfileManager(String apiKey) {
        super(apiKey);
    }

    /**
     * Creates a manager that sends its requests with an API key, and may refuse redirects.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     * @param disableRedirects {@code true} to add {@code redirect=0} to every request and not follow redirects
     */
    public OptimizationProfileManager(String apiKey, boolean disableRedirects) {
        super(apiKey, disableRedirects);
    }

    /**
     * Lists the optimization profiles: {@code GET
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/data-list}.
     *
     * @return the profiles
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfilesResponse getOptimizationProfiles() throws APIException {
        URIBuilder builder = v5Builder(PROFILES_DATA_LIST_EP);
        return this.makeRequest(RequestMethod.GET, builder, (HttpEntity) null, OptimizationProfilesResponse.class);
    }

    /**
     * Gets one optimization profile: {@code GET
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/{profileId}}.
     *
     * @param profileId the profile ID
     * @return the profile
     * @throws IllegalArgumentException if {@code profileId} is {@code null}, empty, {@code .} or {@code ..}, or
     *     contains {@code /}, {@code \} or {@code ;}; nothing is sent
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfile getOptimizationProfileById(String profileId) throws APIException {
        URIBuilder builder = v5Builder(PROFILES_EP, profileId);
        return readProfile(this.makeRequest(RequestMethod.GET, builder, (HttpEntity) null, JsonElement.class));
    }

    /**
     * Creates an optimization profile: {@code POST https://wh.route4me.com/modules/api/v5.0/optimization-profiles},
     * with the request as the JSON body.
     *
     * @param request the profile
     * @return the created profile
     * @throws IllegalArgumentException if {@code request} is {@code null}; nothing is sent
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfile createOptimizationProfile(OptimizationProfileCreateRequest request) throws APIException {
        requireRequest(request);
        URIBuilder builder = v5Builder(PROFILES_EP);
        return readProfile(this.makeRequest(RequestMethod.POST, builder, this.gson.toJson(request), JsonElement.class));
    }

    /**
     * Updates an optimization profile: {@code PUT
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/{profileId}}, with the request as the JSON body.
     *
     * @param profileId the profile ID
     * @param request the values to change. Omitted settings stay unchanged.
     * @return the updated profile
     * @throws IllegalArgumentException if {@code profileId} is {@code null}, empty, {@code .} or {@code ..}, or
     *     contains {@code /}, {@code \} or {@code ;}, or {@code request} is {@code null}; nothing is sent
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfile updateOptimizationProfile(String profileId, OptimizationProfileCreateRequest request)
            throws APIException {
        requireRequest(request);
        URIBuilder builder = v5Builder(PROFILES_EP, profileId);
        return readProfile(this.makeRequest(RequestMethod.PUT, builder, this.gson.toJson(request), JsonElement.class));
    }

    /** Reads a single profile under {@code data}, accepting the flat response as well. */
    private OptimizationProfile readProfile(JsonElement reply) throws APIException {
        if (reply != null && reply.isJsonObject() && reply.getAsJsonObject().has("data")) {
            reply = reply.getAsJsonObject().get("data");
        }
        try {
            return this.gson.fromJson(reply, OptimizationProfile.class);
        } catch (JsonParseException | IllegalStateException ex) {
            throw new APIException("Could not read the optimization profile", ex);
        }
    }

    /**
     * Deletes an optimization profile: {@code DELETE
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/{profileId}}.
     *
     * @param profileId the profile ID
     * @return {@code true}; an error status throws instead
     * @throws IllegalArgumentException if {@code profileId} is {@code null}, empty, {@code .} or {@code ..}, or
     *     contains {@code /}, {@code \} or {@code ;}; nothing is sent
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public boolean deleteOptimizationProfile(String profileId) throws APIException {
        URIBuilder builder = v5Builder(PROFILES_EP, profileId);
        this.makeRequest(RequestMethod.DELETE, builder, "", String.class);
        return true;
    }

    /**
     * Saves optimization profile entities: {@code POST
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/save-entities}, with the request as the JSON body.
     *
     * @param request the entities
     * @return the saved entities
     * @throws IllegalArgumentException if {@code request} is {@code null}; nothing is sent
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfileSaveEntities saveEntities(OptimizationProfileSaveEntities request) throws APIException {
        requireRequest(request);
        URIBuilder builder = v5Builder(PROFILES_SAVE_ENTITIES_EP);
        return this.makeRequest(RequestMethod.POST, builder, this.gson.toJson(request),
                OptimizationProfileSaveEntities.class);
    }

    /**
     * Deletes whole optimization profiles with {@code POST
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/delete-entities}, with the request as the JSON
     * body. The API skips the default profile.
     *
     * @param request the IDs of the profiles to delete
     * @return the answer of the API
     * @throws IllegalArgumentException if {@code request} is {@code null}; nothing is sent
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfileSaveEntities deleteEntities(OptimizationProfileDeleteEntitiesRequest request)
            throws APIException {
        requireRequest(request);
        URIBuilder builder = v5Builder(PROFILES_DELETE_ENTITIES_EP);
        return this.makeRequest(RequestMethod.POST, builder, this.gson.toJson(request),
                OptimizationProfileSaveEntities.class);
    }

    /**
     * Gets the entities of optimization profiles: {@code POST
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/get-entities}, with {@code {"items": [{"id":
     * ...}]}} as the JSON body, one item per profile.
     *
     * @param profileIds the profile IDs
     * @return the entities
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfileSaveEntities getEntities(String... profileIds) throws APIException {
        List<OptimizationProfileDeleteEntitiesRequestItem> items = new ArrayList<>();
        if (profileIds != null) {
            for (String profileId : profileIds) {
                OptimizationProfileDeleteEntitiesRequestItem item = new OptimizationProfileDeleteEntitiesRequestItem();
                item.setId(profileId);
                items.add(item);
            }
        }
        OptimizationProfileDeleteEntitiesRequest request = new OptimizationProfileDeleteEntitiesRequest();
        request.setItems(items);
        URIBuilder builder = v5Builder(PROFILES_GET_ENTITIES_EP);
        return this.makeRequest(RequestMethod.POST, builder, this.gson.toJson(request),
                OptimizationProfileSaveEntities.class);
    }

    /**
     * Gets the template of the optimization profile entities: {@code POST
     * https://wh.route4me.com/modules/api/v5.0/optimization-profiles/get-entities-template}, with no body.
     *
     * @return the template
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public OptimizationProfileSaveEntities getEntitiesTemplate() throws APIException {
        URIBuilder builder = v5Builder(PROFILES_GET_ENTITIES_TEMPLATE_EP);
        return this.makeRequest(RequestMethod.POST, builder, (HttpEntity) null, OptimizationProfileSaveEntities.class);
    }

    /**
     * Assigns an optimization profile to a group of orders: {@code POST
     * https://wh.route4me.com/modules/api/v5.0/orders/aggregation/assign-optimization-profile}, with {@code
     * {"group_id": ..., "optimization_profile_id": ...}} as the JSON body.
     *
     * @param groupId the ID of the group of orders; required
     * @param optimizationProfileId the ID of the optimization profile, from {@link #getOptimizationProfiles()};
     *     required
     * @return the answer of the API
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     * @throws IllegalArgumentException if {@code groupId} or {@code optimizationProfileId} is {@code null} or empty;
     *     nothing is sent
     */
    public OptimizationProfileAssignResponse assignOptimizationProfile(String groupId, String optimizationProfileId)
            throws APIException {
        requireText(groupId, "group_id");
        requireText(optimizationProfileId, "optimization_profile_id");
        OptimizationProfileAssignRequest request = new OptimizationProfileAssignRequest();
        request.setGroupId(groupId);
        request.setOptimizationProfileId(optimizationProfileId);
        URIBuilder builder = v5Builder(ASSIGN_TO_ORDERS_GROUP_EP);
        return this.makeRequest(RequestMethod.POST, builder, this.gson.toJson(request),
                OptimizationProfileAssignResponse.class);
    }


    /** Rejects a required text that is {@code null} or empty, before any request is sent. */
    private static void requireText(String value, String name) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
