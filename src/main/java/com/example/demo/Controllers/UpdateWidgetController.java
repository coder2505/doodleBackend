package com.example.demo.Controllers;

import com.example.demo.Models.Payload;
import com.example.demo.Models.Room;
import com.example.demo.Models.UserRoom;
import com.example.demo.Models.UserRoomKey;
import com.example.demo.Repository.FCMSendDataLoad;
import com.example.demo.Repository.PayloadRepository;
import com.example.demo.Repository.RoomRepository;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Repository.UserRoomRepository;
import com.example.demo.Services.SupabaseStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RequestMapping("/widget")
@RestController
public class UpdateWidgetController {

    private final UserRoomRepository userRoomRepository;
    private final FCMSendDataLoad fcmSendDataLoad;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final PayloadRepository payloadRepository;
    private final SupabaseStorageService supabaseStorageService;

    public UpdateWidgetController(
            UserRoomRepository userRoomRepository,
            FCMSendDataLoad fcmSendDataLoad,
            UserRepository userRepository,
            RoomRepository roomRepository,
            PayloadRepository payloadRepository,
            SupabaseStorageService supabaseStorageService
    ) {
        this.userRoomRepository = userRoomRepository;
        this.fcmSendDataLoad = fcmSendDataLoad;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.payloadRepository = payloadRepository;
        this.supabaseStorageService = supabaseStorageService;
    }

    @GetMapping("/getText")
    public Map<String, String> getWidgetText(
            @RequestAttribute("user_id") String userId,
            @RequestParam(required = false) Long roomCode
    ) {
        Long roomId = resolveRoomCode(UUID.fromString(userId), roomCode);

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "roomId does not exist"
                ));

        Payload roomPayload = room.getPayload();
        String backgroundColor = (roomPayload != null && roomPayload.getBackgroundColor() != null && !roomPayload.getBackgroundColor().isBlank())
                ? roomPayload.getBackgroundColor()
                : "#FFFFFF";
        String bitmapHash = (roomPayload != null && roomPayload.getBitmapHash() != null)
                ? roomPayload.getBitmapHash()
                : "";
        String updatedByUser = (roomPayload != null && roomPayload.getUpdatedByUser() != null && !roomPayload.getUpdatedByUser().isBlank())
                ? roomPayload.getUpdatedByUser()
                : "user123";

        Map<String, String> response = new HashMap<>();
        response.put("roomCode", room.getRoom_id().toString());
        response.put("roomName", room.getRoom_name());
        response.put("backgroundColor", backgroundColor);
        response.put("bitmapHash", bitmapHash);
        response.put("updatedByUser", updatedByUser);
        log.info("GET /widget/getText roomCode={} backgroundColor={} bitmapHash={} updatedByUser={}",
                room.getRoom_id(), backgroundColor, bitmapHash, updatedByUser);
        return response;
    }

    @PostMapping(value = "/doodle", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> updateDoodle(
            @RequestParam(value = "roomCode", required = false) Long requestedRoomCode,
            @RequestParam("backgroundColor") String rawBackgroundColor,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestAttribute("user_id") String userId
    ) throws IOException {
        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty doodle cannot be uploaded");
        }
        byte[] pngBytes = image.getBytes();
        if (pngBytes.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty doodle cannot be uploaded");
        }

        UUID userUuid = UUID.fromString(userId);
        String backgroundColor = (rawBackgroundColor == null || rawBackgroundColor.isBlank())
                ? "#FFFFFF"
                : rawBackgroundColor.trim();
        Long roomCode = resolveRoomCode(userUuid, requestedRoomCode);

        String userName = userRepository.findById(userUuid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found"))
                .getUser_name();

        Room room = roomRepository.findById(roomCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "roomId does not exist"));

        String newBitmapHash = buildBitmapFileName(pngBytes, userName);
        Payload existingPayload = room.getPayload();
        String oldBitmapHash = existingPayload != null ? existingPayload.getBitmapHash() : null;
        log.info("POST /widget/doodle roomCode={} roomName={} sender={} bytes={} oldHash={} newHash={}",
                roomCode, room.getRoom_name(), userName, pngBytes.length, oldBitmapHash, newBitmapHash);

        supabaseStorageService.uploadRoomPng(room.getRoom_name(), newBitmapHash, oldBitmapHash, pngBytes);

        String updatedByUser = (userName != null && !userName.isBlank()) ? userName : "user123";

        if (existingPayload == null) {
            Payload saved = payloadRepository.save(Payload.builder()
                    .backgroundColor(backgroundColor)
                    .bitmapHash(newBitmapHash)
                    .updatedByUser(updatedByUser)
                    .build());
            roomRepository.updatePayload(saved.getPayloadId(), roomCode);
        } else {
            payloadRepository.updatePayload(backgroundColor, newBitmapHash, updatedByUser, existingPayload.getPayloadId());
        }

        List<UserRoom> recipients = userRoomRepository.findMembersOfRoom(roomCode).stream()
                .filter(member -> member.getUserRoomKey() != null
                        && !userUuid.equals(member.getUserRoomKey().getUser_id())
                        && member.getUser() != null
                        && member.getUser().getFcm_token() != null
                        && !member.getUser().getFcm_token().isBlank())
                .toList();

        if (!recipients.isEmpty()) {
            log.info("Sending FCM doodle update roomCode={} recipients={} hash={} updatedByUser={}",
                    roomCode, recipients.size(), newBitmapHash, updatedByUser);
            Map<String, String> fcmPayload = new HashMap<>();
            fcmPayload.put("roomCode", roomCode.toString());
            fcmPayload.put("updated", "true");
            fcmPayload.put("backgroundColor", backgroundColor);
            fcmPayload.put("bitmapHash", newBitmapHash);
            fcmPayload.put("updatedByUser", updatedByUser);
            fcmSendDataLoad.SendNotif(recipients, userName, fcmPayload);
        } else {
            log.info("No other FCM recipients found for roomCode={}", roomCode);
        }

        Map<String, String> response = new HashMap<>();
        response.put("roomCode", roomCode.toString());
        response.put("backgroundColor", backgroundColor);
        response.put("bitmapHash", newBitmapHash);
        response.put("updatedByUser", updatedByUser);
        return response;
    }

    private Long resolveRoomCode(UUID userId, Long requestedRoomCode) {
        if (requestedRoomCode != null) {
            UserRoom membership = userRoomRepository
                    .findByUserRoomKey(new UserRoomKey(userId, requestedRoomCode))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "user is not a member of room " + requestedRoomCode
                    ));
            return membership.getRoom().getRoom_id();
        }
        List<UserRoom> rooms = userRoomRepository.findRoomIDByUserId(userId);
        if (rooms.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "user not in a room");
        }
        return rooms.getFirst().getRoom().getRoom_id();
    }

    private String buildBitmapFileName(byte[] pngBytes, String senderName) {
        String hashPrefix = sha256Prefix(pngBytes);
        String sanitizedSender = (senderName == null ? "" : senderName.trim())
                .replaceAll("[^a-zA-Z0-9_-]", "");
        if (sanitizedSender.isBlank()) {
            sanitizedSender = "user";
        }
        if (sanitizedSender.length() > 32) {
            sanitizedSender = sanitizedSender.substring(0, 32);
        }
        return hashPrefix + "_" + sanitizedSender + ".png";
    }

    private String sha256Prefix(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder sb = new StringBuilder(16);
            for (int i = 0; i < 8 && i < digest.length; i++) {
                sb.append(String.format("%02x", digest[i]));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
    }
}
