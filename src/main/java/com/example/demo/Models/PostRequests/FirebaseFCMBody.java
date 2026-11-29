package com.example.demo.Models.PostRequests;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

//{
//        "message": {
//        "token": "bk3RNwTe3H0...",
//        "data": {
//        "text": "...",
//        "color": "...",
//        "font": "...",
//        "size": "..."
//        }
//      }
//   }

@Data
@Builder
public class FirebaseFCMBody {

    private Message message;

    @Builder
    @Data
    public static class Message{

        String token;
        Map<String, String> data;

//        private Notification notification;
//        private _Data data;

//        @Builder
//        @Data
//        public static class Notification{
//
//            String body;
//            String title;
//
//        }

//        @Builder
//        @Data
//        public static class _Data{
//
//            Map<String, String> payload;
//
//        }

    }


}
