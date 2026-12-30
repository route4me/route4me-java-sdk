package com.route4me.sdk.examples.podworkflow;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.podworkflow.PodWorkflow;
import com.route4me.sdk.services.podworkflow.PodWorkflowManager;
import com.route4me.sdk.services.podworkflow.PodWorkflowResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creates a proof-of-delivery workflow with {@link PodWorkflowManager#createPodWorkflow}. Set {@code R4M_API_KEY}
 * to a test account's key and {@code WORKFLOW_IDENTIFIER} to a unique, caller-chosen workflow identifier, such as
 * {@code delivery-signature}. Use 1 to 128 letters, digits, dashes or underscores for {@code workflow_id}.
 * The account must support the signature action. The server returns a separate
 * {@code workflow_guid} for reading, updating or deleting the created workflow.
 */
public class CreatePodWorkflow {
    public static void main(String[] args) {
        String identifier = System.getenv("WORKFLOW_IDENTIFIER");
        if (identifier == null || !identifier.matches("[A-Za-z0-9_-]{1,128}")) {
            System.err.println("Use 1-128 letters, digits, dashes or underscores for WORKFLOW_IDENTIFIER.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (PodWorkflowManager manager = new PodWorkflowManager(apiKey)) {
            PodWorkflowResponse response = manager.createPodWorkflow(signatureWorkflow(identifier));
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

    /** A workflow must have at least one completion or failure action. */
    static PodWorkflow signatureWorkflow(String identifier) {
        Map<String, Object> signature = new LinkedHashMap<>();
        signature.put("title", "Signature");
        signature.put("type", "signature");
        signature.put("required", true);

        PodWorkflow workflow = new PodWorkflow();
        workflow.setWorkflowId(identifier);
        workflow.setTitle("Test POD Workflow");
        workflow.setIsEnabled(true);
        workflow.setIsDefault(false);
        workflow.setDoneActions(Collections.singletonList(signature));
        return workflow;
    }
}
