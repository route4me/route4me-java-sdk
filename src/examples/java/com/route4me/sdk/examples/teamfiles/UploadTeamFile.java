package com.route4me.sdk.examples.teamfiles;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.teamfiles.TeamFilesManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Uploads a file to team storage with {@link TeamFilesManager#uploadTeamFile}. Pass the file path as the only
 * argument, set {@code R4M_API_KEY} to a test account's key, and optionally set {@code TEAM_FILE_TAGS} to the tags
 * string to send unchanged. The file is read into memory and uploaded in one request.
 */
public class UploadTeamFile {
    public static void main(String[] args) {
        if (args.length != 1 || args[0].trim().isEmpty()) {
            System.err.println("Usage: UploadTeamFile <path of a file to upload to a test account>");
            return;
        }
        Path file = Paths.get(args[0]);
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            System.err.println("The upload path must name a readable file.");
            return;
        }
        try (TeamFilesManager manager = new TeamFilesManager(System.getenv("R4M_API_KEY"))) {
            byte[] content = Files.readAllBytes(file);
            String result = manager.uploadTeamFile(file.getFileName().toString(), content,
                    System.getenv("TEAM_FILE_TAGS"));
            System.out.println(result == null ? "The upload response was empty." : result);
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
