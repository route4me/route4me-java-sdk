package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.services.vehicles.VehicleProfile;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CreateVehicleProfileV5Test {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void sendsAllFiveMeasurementsAndTheirUnits() throws Exception {
        http.respond(200, MockHttp.json("{'vehicle_profile_id':3,'height_unit':'ft','width_unit':'ft',"
                + "'length_unit':'ft','weight_unit':'lb','max_weight_per_axle_unit':'lb'}"));
        try (VehiclesManagerV5 manager = http.install(new VehiclesManagerV5(MockHttp.API_KEY))) {
            VehicleProfile created = manager.createVehicleProfile(CreateVehicleProfileV5.exampleProfile());
            assertEquals(Integer.valueOf(3), created.getVehicleProfileId());
            assertEquals("ft", created.getHeightUnit());
            assertEquals("ft", created.getWidthUnit());
            assertEquals("ft", created.getLengthUnit());
            assertEquals("lb", created.getWeightUnit());
            assertEquals("lb", created.getMaxWeightPerAxleUnit());
        }
        http.request().assertEndpoint("POST", "wh.route4me.com", "/modules/api/v5.0/vehicle-profiles")
                .assertApiKeyAsBearer().assertJson("name", "SDK example vehicle profile")
                .assertJson("height", 10.0).assertJson("height_unit", "ft")
                .assertJson("width", 8.0).assertJson("width_unit", "ft")
                .assertJson("length", 24.0).assertJson("length_unit", "ft")
                .assertJson("weight", 12000.0).assertJson("weight_unit", "lb")
                .assertJson("max_weight_per_axle", 8000.0).assertJson("max_weight_per_axle_unit", "lb");
    }
}
