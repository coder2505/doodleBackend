package com.example.demo.Controllers;

import com.example.demo.Models.PostRequests.UpdateText;
import com.example.demo.Models.Room;
import com.example.demo.Models.Text;
import com.example.demo.Models.UserRoom;
import com.example.demo.Models.UserRoomKey;
import com.example.demo.Repository.FCMSendDataLoad;
import com.example.demo.Repository.RoomRepository;
import com.example.demo.Repository.TextRepository;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Repository.UserRoomRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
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
    private final TextRepository textRepository;

    public UpdateWidgetController(
            UserRoomRepository userRoomRepository,
            FCMSendDataLoad fcmSendDataLoad,
            UserRepository userRepository,
            RoomRepository roomRepository,
            TextRepository textRepository
    ) {
        this.userRoomRepository = userRoomRepository;
        this.fcmSendDataLoad = fcmSendDataLoad;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.textRepository = textRepository;
    }

    @GetMapping("/getText")
    public String getWidgetText(
            @RequestAttribute("user_id") String userId,
            @RequestParam(required = false) Long roomCode
    ) {
        Long roomId = resolveRoomCode(UUID.fromString(userId), roomCode);

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "roomId does not exist"
                ));

        Text text = room.getText();
        if (text == null || text.getText() == null) {
            return "";
        }
        return text.getText();
    }

    @PostMapping("/text")
    public void updateText(
            @RequestBody UpdateText updateText,
            @RequestAttribute("user_id") String userId
    ) throws IOException {
        UUID userUuid = UUID.fromString(userId);
        String textPayload = updateText.getPayload();
        String color = updateText.getColor();
        String font = updateText.getFont();
        String size = (updateText.getSize() == null || updateText.getSize().isBlank())
                ? "M"
                : updateText.getSize();

        Long roomCode = resolveRoomCode(userUuid, updateText.getRoomCode());

        String userName = userRepository.findById(userUuid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found"))
                .getUser_name();

        Room room = roomRepository.findById(roomCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "roomId does not exist"));

        Text roomText = room.getText();
        if (roomText == null) {
            Text text = textRepository.save(Text.builder()
                    .text(textPayload)
                    .background(color)
                    .font(font)
                    .size(size)
                    .build());
            roomRepository.updateResource(text.getTextid(), roomCode);
        } else {
            textRepository.updateResource(textPayload, color, font, size, roomText.getTextid());
        }

        List<UserRoom> membersOfRoom = userRoomRepository.findMembersOfRoom(roomCode);

        Map<String, String> payload = new HashMap<>();
        payload.put("roomCode", roomCode.toString());
        payload.put("text", textPayload);
        payload.put("color", color);
        payload.put("font", font);
        payload.put("size", size);

        log.debug(color);
        fcmSendDataLoad.SendNotif(membersOfRoom, userName, payload);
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
}
