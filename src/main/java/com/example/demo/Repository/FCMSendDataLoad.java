package com.example.demo.Repository;

import com.example.demo.Configurations.WebClientConfig;
import com.example.demo.Models.PostRequests.FirebaseFCMBody;
import com.example.demo.Models.UserRoom;
import com.example.demo.Services.FCMTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Repository;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Repository
public class FCMSendDataLoad {

    private final WebClientConfig webClient;
    private final FCMTokenService fcmTokenService;
    private final UserRepository userRepository;

    public FCMSendDataLoad(
            WebClientConfig webClient,
            FCMTokenService fcmTokenService,
            UserRepository userRepository
    ) {
        this.webClient = webClient;
        this.fcmTokenService = fcmTokenService;
        this.userRepository = userRepository;
    }

    @Async("fcmTaskExecutor")
    public void SendNotif(List<UserRoom> membersOfRoom, String userName,
                          Map<String, String> payload) {
        if (membersOfRoom == null || membersOfRoom.isEmpty()) {
            return;
        }

        final String fcmToken;
        try {
            fcmToken = fcmTokenService.getAccessToken();
        } catch (Exception e) {
            log.error("Failed to fetch Firebase access token for async FCM dispatch", e);
            return;
        }

        Set<String> seenTokens = new HashSet<>();
        for (UserRoom r : membersOfRoom) {
            if (r == null || r.getUser() == null) {
                continue;
            }
            String deviceToken = r.getUser().getFcm_token();
            if (deviceToken == null || deviceToken.isBlank() || !seenTokens.add(deviceToken)) {
                continue;
            }

            FirebaseFCMBody body =
                    FirebaseFCMBody.builder().message(
                            FirebaseFCMBody.Message.builder().token(deviceToken).
                                    data(payload).build()
                    ).build();

            try {
                var resp = webClient.webClient().post()
                        .uri("/messages:send")
                        .header("Authorization", "Bearer " + fcmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(body)
                        .retrieve()
                        .toBodilessEntity()
                        .timeout(WebClientConfig.RESPONSE_TIMEOUT)
                        .block();
                log.info("FCM sent to user={} status={}", r.getUser().getUser_name(), resp != null ? resp.getStatusCode() : "null");
            } catch (WebClientResponseException e) {
                String responseBody = e.getResponseBodyAsString();
                log.error("FCM failed user={} status={} body={}", r.getUser().getUser_name(), e.getStatusCode(), responseBody);
                if (e.getStatusCode().value() == 404 || responseBody.contains("UNREGISTERED")) {
                    membersOfRoom.stream()
                            .filter(m -> m != null && m.getUser() != null && deviceToken.equals(m.getUser().getFcm_token()))
                            .forEach(m -> {
                                userRepository.updateFcmToken(m.getUser().getUser_id(), null);
                                log.info("Cleared unregistered FCM token for user={}", m.getUser().getUser_name());
                            });
                }
            } catch (Exception e) {
                log.error("FCM error user={}", r.getUser().getUser_name(), e);
            }
        }

        log.debug(membersOfRoom.toString());
    }

}
