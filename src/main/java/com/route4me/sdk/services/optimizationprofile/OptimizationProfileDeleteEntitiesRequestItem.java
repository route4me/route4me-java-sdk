package com.route4me.sdk.services.optimizationprofile;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

/** One optimization profile in an {@link OptimizationProfileDeleteEntitiesRequest}. */
@Data
public class OptimizationProfileDeleteEntitiesRequestItem {
    /** The ID of the whole optimization profile ({@code id}). The API skips the default profile on deletion. */
    @SerializedName("id")
    private String id;
}
