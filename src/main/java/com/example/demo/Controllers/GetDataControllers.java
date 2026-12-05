package com.example.demo.Controllers;

import com.example.demo.Models.Payload;
import com.example.demo.Models.Room;
import com.example.demo.Models.Text;
import com.example.demo.Models.UserRoom;
import com.example.demo.Models.UserRoomKey;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Repository.UserRoomRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RequestMapping("/get")
@RestController
public class GetDataControllers {

    private final UserRepository userRepository;
    private final UserRoomRepository userRoomRepository;

    public GetDataControllers(UserRepository userRepository, UserRoomRepository userRoomRepository) {
        this.userRepository = userRepository;
        this.userRoomRepository = userRoomRepository;
    }

    @GetMapping("/roomDetails")
    public List<Map<String, String>> getRoomDetails(@RequestAttribute("user_id") String user_id) {
        List<UserRoom> rooms = userRoomRepository.findRoomIDByUserId(UUID.fromString(user_id));

        if (rooms.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "user not in a room");
        }

        List<Map<String, String>> result = new ArrayList<>();
        for (UserRoom ur : rooms) {
            Room room = ur.getRoom();
            Map<String, String> map = new HashMap<>();
            map.put("roomCode", room.getRoom_id().toString());
            map.put("roomName", room.getRoom_name());

            Payload roomPayload = room.getPayload();
            Text roomText = room.getText();
            if (roomPayload != null) {
                if (roomPayload.getBackgroundColor() != null) {
                    map.put("backgroundColor", roomPayload.getBackgroundColor());
                }
                if (roomPayload.getBitmapHash() != null) {
                    map.put("bitmapHash", roomPayload.getBitmapHash());
                }
            } else if (roomText != null) {
                if (roomText.getBackground() != null) map.put("backgroundColor", roomText.getBackground());
                if (roomText.getElements() != null) map.put("elementsJson", roomText.getElements());
            }
            result.add(map);
        }

        log.info("GET /get/roomDetails user={} rooms={}", user_id, result.size());
        return result;
    }

    @GetMapping("/roomMembers")
    public List<String> getMembers(
            @RequestAttribute("user_id") String user_id,
            @RequestParam(required = false) Long roomCode
    ) {
        UUID userUuid = UUID.fromString(user_id);
        Long resolvedRoomCode;

        if (roomCode != null) {
            userRoomRepository.findByUserRoomKey(new UserRoomKey(userUuid, roomCode))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "user is not a member of room " + roomCode
                    ));
            resolvedRoomCode = roomCode;
        } else {
            List<UserRoom> rooms = userRoomRepository.findRoomIDByUserId(userUuid);
            if (rooms.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "user not in a room");
            }
            resolvedRoomCode = rooms.getFirst().getRoom().getRoom_id();
        }

        log.debug("room code" + resolvedRoomCode);
        return userRepository.memberNames(resolvedRoomCode);
    }
}
