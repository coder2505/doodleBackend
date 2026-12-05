package com.example.demo.Repository;

import com.example.demo.Configurations.WebClientConfig;
import com.example.demo.Models.PostRequests.FirebaseFCMBody;
import com.example.demo.Models.UserRoom;
import com.example.demo.Services.FCMTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@Repository
public class FCMSendDataLoad {

    private final WebClientConfig webClient;
    private final FCMTokenService fcmTokenService;

    public FCMSendDataLoad(WebClientConfig webClient, FCMTokenService fcmTokenService) {
        this.webClient = webClient;
        this.fcmTokenService = fcmTokenService;
    }

    public void SendNotif(List<UserRoom> membersOfRoom, String userName,
                          Map<String, String> payload) throws IOException {

        String fcmToken = fcmTokenService.getAccessToken();

        for (UserRoom r : membersOfRoom) {

            FirebaseFCMBody body =
                    FirebaseFCMBody.builder().message(
                            FirebaseFCMBody.Message.builder().token(r.getUser()
                                            .getFcm_token()).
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
                        .block();
                log.info("FCM sent to user={} status={}", r.getUser().getUser_name(), resp != null ? resp.getStatusCode() : "null");
            } catch (WebClientResponseException e) {
                log.error("FCM failed user={} status={} body={}", r.getUser().getUser_name(), e.getStatusCode(), e.getResponseBodyAsString());
                throw e;
            }

        }


        log.debug(membersOfRoom.toString());


    }

}
