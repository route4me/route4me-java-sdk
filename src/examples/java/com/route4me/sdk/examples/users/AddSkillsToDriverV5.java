package com.route4me.sdk.examples.users;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.users.TeamManagementManagerV5;
import java.io.IOException;

/**
 * Adds skills to a driver with {@link TeamManagementManagerV5#addSkillsToDriver(long, String[])}.
 * Set {@code MEMBER_ID} to a driver of a test account. The helper reads the member before PATCH and
 * preserves the skills, custom data and assignments returned by the lookup. Use a key that can view
 * assigned facilities because the update can clear hidden facility links.
 */
public class AddSkillsToDriverV5 {
    public static void main(String[] args) {
        String memberId = System.getenv("MEMBER_ID");
        if (memberId == null || memberId.isEmpty()) {
            System.err.println("Set MEMBER_ID to a driver of a test account; this example adds skills to it.");
            return;
        }
        Long driverId = ExampleInput.toLong("MEMBER_ID", memberId);
        if (driverId == null || driverId <= 0) {
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY for the test account.");
            return;
        }
        try (TeamManagementManagerV5 manager = new TeamManagementManagerV5(apiKey)) {
            manager.addSkillsToDriver(driverId, new String[] {"Forklift", "Hazmat"});
            System.out.println("Driver skills update sent.");
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
