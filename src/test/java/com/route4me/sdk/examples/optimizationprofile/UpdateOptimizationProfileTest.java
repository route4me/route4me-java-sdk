package com.route4me.sdk.examples.optimizationprofile;

import com.route4me.sdk.services.optimizationprofile.OptimizationProfile;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileManager;
import com.route4me.sdk.testsupport.MockHttp;
import java.util.Collections;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class UpdateOptimizationProfileTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void renameSendsOnlyTheNewNameAndReadsTheUpdatedProfile() throws Exception {
        http.respond(200, MockHttp.json("{'data':{'profile_name':'Weekend','optimization_profile_id':'PROF-1',"
                + "'bundling_settings_mode':3,'bundling_settings_mode_params':['customer_po'],"
                + "'max_stops_count':25}}"));
        try (OptimizationProfileManager manager = http.install(new OptimizationProfileManager(MockHttp.API_KEY))) {
            OptimizationProfile profile = UpdateOptimizationProfile.renameProfile(manager, "PROF-1", "Weekend");
            assertEquals("Weekend", profile.getProfileName());
            assertEquals("PROF-1", profile.getOptimizationProfileId());
            assertEquals(Integer.valueOf(3), profile.getBundlingSettingsMode());
            assertNull(profile.getBundlingSettingsModeParams());
            assertEquals(Integer.valueOf(25), profile.getMaxStopsCount());
        }
        http.request().assertEndpoint("PUT", "wh.route4me.com", "/modules/api/v5.0/optimization-profiles/PROF-1")
                .assertApiKeyAsBearer().assertJson("profile_name", "Weekend");
        assertEquals(Collections.singleton("profile_name"), http.request().jsonKeys());
    }
}
