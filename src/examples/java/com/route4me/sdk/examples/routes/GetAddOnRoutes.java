package com.route4me.sdk.examples.routes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.RoutingManagerV5;
import java.io.IOException;

/** Lists the first ten add-on routes with {@link RoutingManagerV5#getAddOnRoutes}. */
public class GetAddOnRoutes {

    public static void main(String[] args) throws APIException, IOException {
        try (RoutingManagerV5 manager = new RoutingManagerV5(System.getenv("R4M_API_KEY"))) {
            JsonObject page = manager.getAddOnRoutes(10, 0);
            if (page != null) {
                for (JsonElement route : page.getAsJsonArray("data")) {
                    System.out.println(route.getAsJsonObject().get("route_id").getAsString());
                }
            }
        }
    }
}
