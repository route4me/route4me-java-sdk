package com.route4me.sdk.services.routedestinations;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

/** The result of {@link RouteDestinationsManager#deleteDestination(long)}. */
@Data
public class DeleteDestinationResponse {
    /** Whether the API deleted the stop ({@code deleted}). Unknown or inaccessible stops return {@code false}. */
    @SerializedName("deleted")
    private Boolean deleted;

    /** The ID of the stop ({@code route_destination_id}). */
    @SerializedName("route_destination_id")
    private Long routeDestinationId;

    /** The UUID of the stop ({@code destination_uuid}). */
    @SerializedName("destination_uuid")
    private String destinationUuid;
}
