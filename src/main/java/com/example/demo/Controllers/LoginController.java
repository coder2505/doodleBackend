package com.example.demo.Controllers;

import com.example.demo.Models.PostRequests.RefreshReq;
import com.example.demo.Models.User;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Security.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/login")
@Slf4j
public class LoginController {

    final private UserRepository userRepository;

    public LoginController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/refresh")
    public ResponseEntity<Map<String, String>> refresh(@RequestBody(required = false) RefreshReq refreshReq) {

        String token = refreshReq != null ? refreshReq.getRefreshToken() : null;
        Claims claims = JwtUtil.parseValidClaimsOrNull(token);
        if (claims == null || claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired");
        }

        final UUID userUuid;
        try {
            userUuid = UUID.fromString(claims.getSubject());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token subject is invalid");
        }

        String access =
                JwtUtil.generateToken(User.builder()
                        .user_id(userUuid).build());


        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "Access Token", access
                ));


    }

    @PostMapping("/user/{username}/{fcmToken}")
    public ResponseEntity<Map<String, String>> createUser(@PathVariable String username, @PathVariable String fcmToken) {

        log.debug("req came in");

        User user =
                userRepository.save(User.builder()
                        .user_name(username)
                        .fcm_token(fcmToken)
                        .build());

        log.debug(user.toString());

        String access =
                JwtUtil.generateToken(user);
        String refresh =
                JwtUtil.generateRefreshToken(user);


        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("R", user.getUser_name(),
                        "user_id", user.getUser_id().toString(),
                        "Access Token", access,
                        "Refresh Token", refresh
                ));

    }

}
