package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehicleLocation;
import com.route4me.sdk.services.vehicles.VehicleLocationResponse;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;
import java.io.PrintStream;
import java.util.List;

/** Lists the latest position of each selected vehicle. Pass vehicle IDs or set the comma-separated VEHICLE_IDS. */
public class GetVehicleLocationsV5 {
    public static void main(String[] args) {
        List<String> ids = vehicleIds(args, System.getenv("VEHICLE_IDS"));
        if (ids == null) {
            return;
        }
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(System.getenv("R4M_API_KEY"))) {
            printLocations(manager, ids, System.out);
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static List<String> vehicleIds(String[] args, String configuredIds) {
        String input = args.length == 0 ? configuredIds : String.join(",", args);
        List<String> ids = ExampleInput.toList("Vehicle IDs", input);
        if (ids != null && ids.isEmpty()) {
            System.err.println("Pass vehicle IDs or set VEHICLE_IDS.");
            return null;
        }
        return ids;
    }

    static void printLocations(VehiclesManagerV5 manager, List<String> ids, PrintStream out) throws APIException {
        VehicleLocationResponse result = manager.getVehicleLocations(ids.toArray(new String[0]));
        if (result == null || result.getData() == null || result.getData().isEmpty()) {
            out.println("No vehicle positions returned.");
            return;
        }
        for (VehicleLocation position : result.getData()) {
            if (position != null) {
                out.println(position.getVehicleId() + ": " + position.getLat() + ", " + position.getLng());
            }
        }
    }
}
