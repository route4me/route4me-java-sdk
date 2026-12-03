package com.route4me.sdk.examples.addressbook;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.responses.StatusResponse;
import com.route4me.sdk.services.addressbook.AddressBookManagerV5;
import java.io.IOException;

/**
 * Reads the result of a finished address book background job with {@link AddressBookManagerV5#getJobResult}.
 * Set {@code R4M_API_KEY} and {@code ADDRESS_BOOK_JOB_ID} to the {@code getJobId()} of a job returned by
 * {@code deleteContacts}, {@code removeAddressBookContactsByAreas} or {@code updateAddressBookContactByAreas}.
 */
public class GetJobResultV5 {
    public static void main(String[] args) {
        String jobId = System.getenv("ADDRESS_BOOK_JOB_ID");
        if (jobId == null || jobId.trim().isEmpty()) {
            System.err.println("Set ADDRESS_BOOK_JOB_ID to the ID of a finished address book background job.");
            return;
        }
        jobId = jobId.trim();
        if (".".equals(jobId) || "..".equals(jobId) || jobId.contains("/") || jobId.contains("\\")
                || jobId.contains(";")) {
            System.err.println("ADDRESS_BOOK_JOB_ID must be one job ID, without path separators.");
            return;
        }
        try (AddressBookManagerV5 manager = new AddressBookManagerV5(System.getenv("R4M_API_KEY"))) {
            StatusResponse response = manager.getJobResult(jobId);
            System.out.println(response);
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
