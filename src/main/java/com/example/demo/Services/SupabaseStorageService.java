package com.example.demo.Services;

import com.example.demo.Configurations.WebClientConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class SupabaseStorageService {

    private final WebClient storageClient;
    private final String supabaseUrl;
    private final String supabaseSecret;
    private final String bucketName;

    public SupabaseStorageService(
            @Value("${supabase.url:}") String supabaseUrl,
            @Value("${supabase.secret:}") String supabaseSecret,
            @Value("${supabase.bucket:doodleStickersPublic}") String bucketName
    ) {
        this.storageClient = WebClientConfig.timeoutWebClientBuilder().build();
        this.supabaseUrl = supabaseUrl == null ? "" : supabaseUrl.trim().replaceAll("/+$", "");
        this.supabaseSecret = supabaseSecret == null ? "" : supabaseSecret.trim();
        this.bucketName = (bucketName == null || bucketName.isBlank()) ? "doodleStickersPublic" : bucketName.trim();
        log.info("SupabaseStorageService initialized bucket={} urlConfigured={}", this.bucketName, !this.supabaseUrl.isBlank());
    }

    public void uploadRoomPng(String roomName, String newFileName, String oldFileName, byte[] pngBytes) {
        if (supabaseUrl.isBlank() || supabaseSecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Supabase storage configuration is missing"
            );
        }

        String uploadUrl = buildObjectUrl(roomName, newFileName);
        log.info("Supabase upload start bucket={} room={} file={} bytes={}", bucketName, roomName, newFileName, pngBytes.length);
        try {
            var response = storageClient.post()
                    .uri(URI.create(uploadUrl))
                    .header("Authorization", "Bearer " + supabaseSecret)
                    .header("apikey", supabaseSecret)
                    .header("x-upsert", "true")
                    .contentType(MediaType.IMAGE_PNG)
                    .bodyValue(pngBytes)
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(WebClientConfig.RESPONSE_TIMEOUT)
                    .block();
            log.info("Supabase upload succeeded status={} url={}", response != null ? response.getStatusCode() : "null", uploadUrl);
        } catch (WebClientResponseException e) {
            log.error("Supabase upload failed status={} body={}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to upload doodle image to storage"
            );
        } catch (Exception e) {
            log.error("Supabase upload error url={}", uploadUrl, e);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to upload doodle image to storage"
            );
        }

        if (oldFileName != null && !oldFileName.isBlank() && !oldFileName.equals(newFileName)) {
            deleteObjectQuietly(roomName, oldFileName);
        }
    }

    private void deleteObjectQuietly(String roomName, String fileName) {
        String deleteUrl = buildObjectUrl(roomName, fileName);
        try {
            var response = storageClient.delete()
                    .uri(URI.create(deleteUrl))
                    .header("Authorization", "Bearer " + supabaseSecret)
                    .header("apikey", supabaseSecret)
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(WebClientConfig.RESPONSE_TIMEOUT)
                    .block();
            log.info("Supabase old file deleted status={} url={}", response != null ? response.getStatusCode() : "null", deleteUrl);
        } catch (WebClientResponseException e) {
            log.warn("Failed to remove previous doodle object {} status={} body={}", deleteUrl, e.getStatusCode(), e.getResponseBodyAsString());
        } catch (Exception e) {
            log.warn("Error removing previous doodle object {}", deleteUrl, e);
        }
    }

    private String buildObjectUrl(String roomName, String fileName) {
        String encodedBucket = UriUtils.encodePathSegment(bucketName, StandardCharsets.UTF_8);
        String encodedRoom = UriUtils.encodePathSegment(roomName == null ? "" : roomName, StandardCharsets.UTF_8);
        String encodedFile = UriUtils.encodePathSegment(fileName, StandardCharsets.UTF_8);
        return supabaseUrl + "/storage/v1/object/" + encodedBucket + "/" + encodedRoom + "/" + encodedFile;
    }
}
