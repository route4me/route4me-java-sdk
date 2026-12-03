package com.route4me.sdk.services.telematics;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import lombok.Data;

/** The {@code {"vendors": [...]}} response of the published V5 directory list, search and comparison operations. */
@Data
public class TelematicsDirectoryV5Response {

    /** Directory entries; list/search omit each entry's features and countries. */
    @SerializedName("vendors")
    private List<TelematicsDirectoryVendorV5> vendors;
}
