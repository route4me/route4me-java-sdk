package com.route4me.sdk.services.telematics;

import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/** A connection from the V5 list or {@link TelematicsManager#getTelematicsConnectionV5(String)}. */
@Getter
public class TelematicsConnectionV5 {
    /** The connection ID. */
    @SerializedName("id") private Long id;
    /** The member who owns this connection. */
    @SerializedName("user_id") private Long userId;
    /** The root member of the owning account. */
    @SerializedName("root_member_id") private Long rootMemberId;
    /** The name of the connection. */
    @SerializedName("name") private String name;
    /** The vendor alias. */
    @SerializedName("vendor") private String vendor;
    /** The vendor ID. */
    @SerializedName("vendor_id") private Long vendorId;
    /** The host at the vendor. */
    @SerializedName("host") private String host;
    /** The account identifier at the vendor. */
    @SerializedName("account_id") private String accountId;
    /** The vendor username. */
    @SerializedName("username") private String username;
    /** The token for selecting this connection. */
    @SerializedName("connection_token") private String connectionToken;
    /** Whether the connection is enabled. */
    @SerializedName("is_enabled") private Boolean isEnabled;
    /** The vehicle position refresh interval in seconds. */
    @SerializedName("vehicle_position_refresh_rate") private Integer vehiclePositionRefreshRate;
    /** The maximum vehicle idle time in seconds. */
    @SerializedName("max_idle_time") private Integer maxIdleTime;
    /** The number of vehicles synchronized. */
    @SerializedName("synced_vehicles_count") private Integer syncedVehiclesCount;
    /** The number of addresses synchronized. */
    @SerializedName("synced_addresses_count") private Integer syncedAddressesCount;
    /** The total number of vehicles. */
    @SerializedName("total_vehicles_count") private Integer totalVehiclesCount;
    /** The total number of addresses. */
    @SerializedName("total_addresses_count") private Integer totalAddressesCount;
    /** When vehicles were last reloaded. */
    @SerializedName("last_vehicles_reload") private String lastVehiclesReload;
    /** When addresses were last reloaded. */
    @SerializedName("last_addresses_reload") private String lastAddressesReload;
    /** When vehicle positions were last reloaded. */
    @SerializedName("last_position_reload") private String lastPositionReload;
    /** Whether vehicle synchronization is enabled. */
    @SerializedName("enable_vehicles_sync") private Boolean enableVehiclesSync;
    /** Whether address synchronization is enabled. */
    @SerializedName("enable_addresses_sync") private Boolean enableAddressesSync;
    /** The connection status reported by the API. */
    @SerializedName("connection_status") private Boolean connectionStatus;
    /** The connection status message. */
    @SerializedName("connection_message") private String connectionMessage;
    /** The numeric connection state. Both {@code 1} and {@code null} indicate an active connection. */
    @SerializedName("connection_state") private Integer connectionState;
    /** The API name for the state, such as {@code active}, {@code degraded} or {@code deactivated_credentials}. */
    @SerializedName("connection_state_label") private String connectionStateLabel;
    /** Custom connection data. */
    @SerializedName("metadata")
    @JsonAdapter(TelematicsConnection.MetadataAdapter.class)
    private Map<String, Object> metadata;
    /** The entities synchronized through this connection. */
    @SerializedName("sync_entities") private List<SyncEntity> syncEntities;
    /** When the connection was created. */
    @SerializedName("created_at") private String createdAt;
    /** When the connection was last updated. */
    @SerializedName("updated_at") private String updatedAt;

    /** A vendor entity and its synchronization progress for this connection. */
    @Getter
    public static class SyncEntity {
        /** The entity ID. */
        @SerializedName("id") private String id;
        /** The entity alias. */
        @SerializedName("alias") private String alias;
        /** The display name. */
        @SerializedName("title") private String title;
        /** Whether this entity is synchronized by default. */
        @SerializedName("default_value") private Boolean defaultValue;
        /** The total number of items for this entity. */
        @SerializedName("total_items") private Integer totalItems;
        /** The number of synchronized items. */
        @SerializedName("synced_items") private Integer syncedItems;
        /** When the entity was last synchronized. */
        @SerializedName("last_sync_timestamp") private String lastSyncTimestamp;
        /** When the entity was created. */
        @SerializedName("created_timestamp") private String createdTimestamp;
    }
}
