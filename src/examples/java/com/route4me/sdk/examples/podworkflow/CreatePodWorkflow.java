package com.route4me.sdk.examples.podworkflow;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.podworkflow.PodWorkflow;
import com.route4me.sdk.services.podworkflow.PodWorkflowManager;
import com.route4me.sdk.services.podworkflow.PodWorkflowResponse;
import java.io.IOException;

/**
 * Creates a proof-of-delivery workflow with {@link PodWorkflowManager#createPodWorkflow}. Set {@code R4M_API_KEY}
 * to a test account's key and {@code WORKFLOW_IDENTIFIER} to a unique, caller-chosen workflow identifier, such as
 * {@code delivery-signature}. This value becomes {@code workflow_id}; the server returns a separate
 * {@code workflow_guid} for reading, updating or deleting the created workflow.
 */
public class CreatePodWorkflow {
    public static void main(String[] args) {
        String identifier = System.getenv("WORKFLOW_IDENTIFIER");
        if (identifier == null || identifier.trim().isEmpty()) {
            System.err.println("Set WORKFLOW_IDENTIFIER to a unique identifier for the new workflow.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (PodWorkflowManager manager = new PodWorkflowManager(apiKey)) {
            PodWorkflow workflow = new PodWorkflow();
            workflow.setWorkflowId(identifier.trim());
            workflow.setTitle("Test POD Workflow");
            workflow.setIsEnabled(true);
            workflow.setIsDefault(false);
            PodWorkflowResponse response = manager.createPodWorkflow(workflow);
            if (response == null || response.getData() == null) {
                System.out.println("No workflow details returned.");
                return;
            }
            System.out.println("Created workflow: " + response.getData().getTitle() + " (GUID: "
                    + response.getData().getWorkflowGuid() + ")");
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
