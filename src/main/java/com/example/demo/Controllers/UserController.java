package com.example.demo.Controllers;

import com.example.demo.Repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@Slf4j
@RequestMapping("/user")
@RestController
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PutMapping("/fcm-token")
    public ResponseEntity<Void> updateFcmToken(
            @RequestAttribute("user_id") String userId,
            @RequestBody Map<String, String> body
    ) {
        String fcmToken = body != null ? body.get("fcmToken") : null;
        if (fcmToken == null || fcmToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fcmToken is required");
        }
        userRepository.updateFcmToken(UUID.fromString(userId), fcmToken.trim());
        log.info("Updated FCM token for user={}", userId);
        return ResponseEntity.noContent().build();
    }
}
