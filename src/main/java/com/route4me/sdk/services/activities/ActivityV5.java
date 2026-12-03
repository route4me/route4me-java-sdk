package com.route4me.sdk.services.activities;

import com.google.gson.annotations.SerializedName;
import com.route4me.sdk.services.users.User;
import lombok.Data;

/** An event from the V5 activity feed; its activity type is preserved as the string returned by the server. */
@Data
public class ActivityV5 {
    /** The activity ID ({@code activity_id}). */
    @SerializedName("activity_id")
    private String id;

    /** The member associated with the activity ({@code member_id}). */
    @SerializedName("member_id")
    private Long memberId;

    /** The activity's Unix timestamp, including any fractional seconds ({@code activity_timestamp}). */
    @SerializedName("activity_timestamp")
    private Number timestamp;

    /** The activity type ({@code activity_type}). */
    @SerializedName("activity_type")
    private String type;

    /** The activity message ({@code activity_message}). */
    @SerializedName("activity_message")
    private String message;

    /** The route associated with the activity ({@code route_id}). */
    @SerializedName("route_id")
    private String routeId;

    /** The destination associated with the activity, when present ({@code route_destination_id}). */
    @SerializedName("route_destination_id")
    private Long routeDestinationId;

    /** The note associated with the activity, when present ({@code note_id}). */
    @SerializedName("note_id")
    private String noteId;

    /** Information about the member who performed the activity ({@code member}). */
    private User member;
}
