package com.route4me.sdk.examples.teamfiles;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.teamfiles.TeamFile;
import com.route4me.sdk.services.teamfiles.TeamFilesManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Uploads a file to team storage with {@link TeamFilesManager#uploadTeamFile}. Pass the file path as the only
 * argument, set {@code R4M_API_KEY} to a test account's key, and optionally set {@code TEAM_FILE_TAGS} to a
 * comma-separated list such as {@code north,fragile}. The file is read into memory and uploaded in one request.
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
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (TeamFilesManager manager = new TeamFilesManager(apiKey)) {
            byte[] content = Files.readAllBytes(file);
            TeamFile result = manager.uploadTeamFile(file.getFileName().toString(), content,
                    System.getenv("TEAM_FILE_TAGS"));
            if (result == null) {
                System.err.println("The upload response was empty.");
                return;
            }
            System.out.println("File " + result.getId() + " (" + result.getName() + ")");
            System.out.println("Processing finished: " + result.getIsFinished());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
