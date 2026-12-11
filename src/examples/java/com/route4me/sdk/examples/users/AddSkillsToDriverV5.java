package com.route4me.sdk.examples.users;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.users.TeamManagementManagerV5;
import com.route4me.sdk.services.users.TeamMember;

/**
 * Assigns skills to a driver with {@link TeamManagementManagerV5#addSkillsToDriver(long, String, String[])}.
 * Set {@code MEMBER_ID} to a driver of a test account. The example updates the driver's custom data.
 */
public class AddSkillsToDriverV5 {
    public static void main(String[] args) {
        String memberId = System.getenv("MEMBER_ID");
        if (memberId == null || memberId.isEmpty()) {
            System.err.println("Set MEMBER_ID to a driver of a test account; this example adds skills to it.");
            return;
        }
        Long driverId = ExampleInput.toLong("MEMBER_ID", memberId);
        if (driverId == null) {
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        TeamManagementManagerV5 manager = new TeamManagementManagerV5(apiKey);
        try {
            TeamMember driver = manager.getTeamMemberById(driverId);
            if (driver == null || driver.getMemberEmail() == null || driver.getMemberEmail().isEmpty()) {
                System.err.println("The driver lookup returned no email address. No skills were sent.");
                return;
            }
            TeamMember updated = manager.addSkillsToDriver(driverId, driver.getMemberEmail(),
                    new String[] {"Forklift", "Hazmat"});
            if (updated == null) {
                System.out.println("Driver skills updated.");
            } else {
                System.out.println("Custom data: " + updated.getCustomData());
            }
        } catch (APIException e) {
            e.printStackTrace();
        }
    }
}
