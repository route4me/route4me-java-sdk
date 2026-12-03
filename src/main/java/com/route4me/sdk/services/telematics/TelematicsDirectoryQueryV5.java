package com.route4me.sdk.services.telematics;

import lombok.Data;
import lombok.experimental.Accessors;

/** Optional query fields for {@link TelematicsManager#searchTelematicsDirectoryV5(TelematicsDirectoryQueryV5)}. */
@Data
@Accessors(chain = true)
public class TelematicsDirectoryQueryV5 {

    /** Vendor coverage size: {@code global}, {@code regional} or {@code local}. */
    private String size;
    /** Whether the vendor is integrated with Route4Me ({@code is_integrated}). */
    private Boolean isIntegrated;
    /** Feature filter ({@code feature}). */
    private String feature;
    /** Country filter ({@code country}). */
    private String country;
    /** Search text ({@code search}). */
    private String search;
    /** Page number ({@code page}). */
    private Integer page;
    /** Number of entries per page ({@code per_page}). */
    private Integer perPage;
}
