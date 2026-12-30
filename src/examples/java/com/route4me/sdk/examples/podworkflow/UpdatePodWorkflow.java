package com.route4me.sdk.examples.podworkflow;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.podworkflow.PodWorkflow;
import com.route4me.sdk.services.podworkflow.PodWorkflowManager;
import com.route4me.sdk.services.podworkflow.PodWorkflowResponse;
import java.io.IOException;

/**
 * Renames a proof-of-delivery workflow: it reads it with {@link PodWorkflowManager#getPodWorkflow} and sends it back
 * with a new title with {@link PodWorkflowManager#updatePodWorkflow}. Set {@code WORKFLOW_ID} to the GUID of a
 * workflow of a test account: the example renames it, preserving its {@code workflow_id} and enabled state.
 */
public class UpdatePodWorkflow {
    public static void main(String[] args) {
        String guid = System.getenv("WORKFLOW_ID");
        if (guid == null || guid.trim().isEmpty()) {
            System.err.println("Set WORKFLOW_ID to the GUID of a proof-of-delivery workflow of a test account; this"
                    + " example renames it.");
            return;
        }
        guid = guid.trim();
        String apiKey = System.getenv("R4M_API_KEY");
        try (PodWorkflowManager manager = new PodWorkflowManager(apiKey)) {
            PodWorkflowResponse fetched = manager.getPodWorkflow(guid);
            if (fetched == null || fetched.getData() == null) {
                System.err.println("No workflow details returned; no update sent.");
                return;
            }
            PodWorkflow workflow = fetched.getData();
            if (workflow.getWorkflowId() == null || workflow.getWorkflowId().trim().isEmpty()
                    || workflow.getIsEnabled() == null || workflow.getTitle() == null
                    || workflow.getTitle().trim().isEmpty()) {
                System.err.println("The workflow is missing workflow_id, is_enabled or title; no update sent.");
                return;
            }
            workflow.setTitle(workflow.getTitle() + " (updated)");
            PodWorkflowResponse updated = manager.updatePodWorkflow(guid, workflow);
            if (updated == null || updated.getData() == null) {
                System.out.println("No updated workflow details returned.");
                return;
            }
            System.out.println("New title: " + updated.getData().getTitle());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
