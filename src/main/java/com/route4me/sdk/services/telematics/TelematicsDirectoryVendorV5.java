package com.route4me.sdk.services.telematics;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import lombok.Data;

/** A vendor in the published V5 directory; comparison replies also include features and countries. */
@Data
public class TelematicsDirectoryVendorV5 {

    /** Vendor ID. */
    @SerializedName("id")
    private Long id;
    /** Vendor name. */
    @SerializedName("name")
    private String name;
    /** Vendor slug. */
    @SerializedName("slug")
    private String slug;
    /** Vendor description. */
    @SerializedName("description")
    private String description;
    /** Logo URL. */
    @SerializedName("logo_url")
    private String logoUrl;
    /** Website URL. */
    @SerializedName("website_url")
    private String websiteUrl;
    /** API documentation URL. */
    @SerializedName("api_docs_url")
    private String apiDocsUrl;
    /** Whether the vendor is integrated with Route4Me. */
    @SerializedName("is_integrated")
    private Boolean isIntegrated;
    /** Coverage size, such as {@code global}. */
    @SerializedName("size")
    private String size;
    /** Features returned by the comparison operation; absent from list/search responses. */
    @SerializedName("features")
    private List<Feature> features;
    /** Countries returned by the comparison operation; absent from list/search responses. */
    @SerializedName("countries")
    private List<Country> countries;

    /** One feature supported by a vendor. */
    @Data
    public static class Feature {
        /** Feature ID. */
        @SerializedName("id")
        private Long id;
        /** Feature name. */
        @SerializedName("name")
        private String name;
        /** Feature slug. */
        @SerializedName("slug")
        private String slug;
        /** Feature group. */
        @SerializedName("feature_group")
        private String featureGroup;
    }

    /** One country served by a vendor. */
    @Data
    public static class Country {
        /** Country ID. */
        @SerializedName("id")
        private Long id;
        /** Country code. */
        @SerializedName("country_code")
        private String countryCode;
        /** Country name. */
        @SerializedName("country_name")
        private String countryName;
    }
}
