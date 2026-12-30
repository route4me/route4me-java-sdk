package com.route4me.sdk.examples.optimizations;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Address;
import com.route4me.sdk.services.routing.DataObject;
import com.route4me.sdk.services.routing.OptimizationParameters;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;
import java.util.Collections;

/**
 * Links an existing order to an existing optimization with {@link RoutingManager#updateOptimization}. Uses
 * {@code R4M_API_KEY}, the optimization ID from the first argument or {@code OPTIMIZATION_PROBLEM_ID}, and the
 * numeric order ID from the second argument or {@code ORDER_ID}. Choose IDs from a test account: the example
 * adds the order to that optimization. If the API refuses the order, it returns HTTP 409 and sets the
 * optimization to state 5 (Error).
 */
public class AddOrderToOptimization {
    public static void main(String[] args) {
        String optimizationId = args.length > 0 ? args[0] : System.getenv("OPTIMIZATION_PROBLEM_ID");
        if (optimizationId == null || optimizationId.trim().isEmpty()) {
            System.err.println("Set OPTIMIZATION_PROBLEM_ID or pass an optimization ID as the first argument.");
            return;
        }
        String orderValue = args.length > 1 ? args[1] : System.getenv("ORDER_ID");
        Integer orderId = ExampleInput.toInteger("ORDER_ID", orderValue);
        if (orderId == null) {
            return;
        }
        if (orderId <= 0) {
            System.err.println("ORDER_ID must be a positive number.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        Address order = new Address();
        order.setOrderId(orderId);
        OptimizationParameters request = new OptimizationParameters();
        request.setProblemId(optimizationId);
        request.setAddresses(Collections.singletonList(order));
        try (RoutingManager manager = new RoutingManager(apiKey)) {
            DataObject response = manager.updateOptimization(request);
            if (response == null) {
                System.out.println("The update completed without an optimization response.");
                return;
            }
            System.out.println("Optimization Problem ID: " + response.getOptimizationProblemId());
            if (response.getAddresses() != null) {
                for (Address address : response.getAddresses()) {
                    if (orderId.equals(address.getOrderId())) {
                        System.out.println("Order " + orderId + ", destination " + address.getRouteDestinationId());
                    }
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
