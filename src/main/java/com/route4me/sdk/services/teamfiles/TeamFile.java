package com.route4me.sdk.services.teamfiles;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;
import lombok.Getter;

/** The file details returned by {@link TeamFilesManager#uploadTeamFile}. */
@Getter
public class TeamFile {
    /** The file ID as text, preserving both numeric IDs and hexadecimal strings. */
    @SerializedName("id")
    private String id;

    /** The file name. */
    @SerializedName("name")
    private String name;

    /** The URL for downloading this file. */
    @SerializedName("download_url")
    private String downloadUrl;

    /** Whether the server has finished processing the upload. */
    @SerializedName("is_finished")
    private Boolean isFinished;

    /** The tags in the form the server returned, preserving both arrays and text. */
    @SerializedName("tags")
    private JsonElement tags;
}
