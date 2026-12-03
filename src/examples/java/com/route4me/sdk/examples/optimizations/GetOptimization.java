package com.route4me.sdk.examples.optimizations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Optimization;
import com.route4me.sdk.services.routing.OptimizationParameters;
import com.route4me.sdk.services.routing.Route;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;

/**
 * Reads an optimization and prints its generated route IDs with {@link RoutingManager#getOptimization}. Set
 * {@code R4M_API_KEY} and pass the optimization ID as the first argument or in {@code OPTIMIZATION_PROBLEM_ID}.
 */
public class GetOptimization {

    public static void main(String[] args) {
        String optimizationProblemId = args.length > 0 ? args[0] : System.getenv("OPTIMIZATION_PROBLEM_ID");
        if (optimizationProblemId == null || optimizationProblemId.trim().isEmpty()) {
            System.err.println("Set OPTIMIZATION_PROBLEM_ID to the ID of one of your optimizations; this example reads"
                    + " it.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (RoutingManager manager = new RoutingManager(apiKey)) {
            Optimization optimization = manager.getOptimization(new OptimizationParameters()
                    .setProblemId(optimizationProblemId));
            if (optimization == null) {
                System.out.println("No optimization was returned.");
                return;
            }
            System.out.println("Optimization Problem ID: " + optimization.getOptimizationProblemId());
            if (optimization.getRoutes() == null || optimization.getRoutes().isEmpty()) {
                System.out.println("No generated routes were returned for this optimization.");
                return;
            }
            for (Route route : optimization.getRoutes()) {
                System.out.println("Route ID: " + route.getId());
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

}
