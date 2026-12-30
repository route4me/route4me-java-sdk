package com.route4me.sdk.examples.podworkflow;

import com.route4me.sdk.services.podworkflow.PodWorkflowManager;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

public class CreatePodWorkflowTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void creationIncludesTheRequiredSignatureAction() throws Exception {
        http.respond(201, MockHttp.json("{'data':{'workflow_guid':'GUID1'}}"));
        try (PodWorkflowManager manager = http.install(new PodWorkflowManager(MockHttp.API_KEY))) {
            manager.createPodWorkflow(CreatePodWorkflow.signatureWorkflow("delivery-signature"));
        }
        http.request().assertEndpoint("POST", "wh.route4me.com", "/modules/api/v5.0/workflows")
                .assertJson("workflow_id", "delivery-signature").assertJson("done_actions[0].title", "Signature")
                .assertJson("done_actions[0].type", "signature").assertJson("done_actions[0].required", true);
    }
}
