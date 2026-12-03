package com.route4me.sdk.examples.accountprofile;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.accountprofile.AccountProfile;
import com.route4me.sdk.services.accountprofile.AccountProfileManager;
import com.route4me.sdk.services.users.User;
import com.route4me.sdk.services.users.UsersManager;
import java.io.IOException;

/**
 * Reads the root account owner's preferred distance unit, following the C# {@code GetAccountPreferredUnit} helper.
 * Set {@code R4M_API_KEY} to a key that can read the account profile and its root owner's user record. The profile's
 * {@code root_member_id} selects the owner for {@link UsersManager#getUser}; the owner's {@code preferred_units}
 * is then printed. This example deliberately uses the deprecated V4 user lookup used by that helper.
 */
public class GetAccountOwnerPreferredUnit {
    @SuppressWarnings("deprecation")
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        try (AccountProfileManager profiles = new AccountProfileManager(apiKey);
                UsersManager users = new UsersManager(apiKey)) {
            AccountProfile profile = profiles.getAccountProfile();
            if (profile == null || profile.getRootMemberId() == null || profile.getRootMemberId() <= 0) {
                System.err.println("The account profile did not include a valid root owner ID.");
                return;
            }
            User owner = users.getUser(profile.getRootMemberId().toString());
            if (owner == null || owner.getPreferredUnits() == null || owner.getPreferredUnits().trim().isEmpty()) {
                System.out.println("No preferred distance unit was returned for the account owner.");
                return;
            }
            System.out.println("Account owner's preferred distance unit: " + owner.getPreferredUnits());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
