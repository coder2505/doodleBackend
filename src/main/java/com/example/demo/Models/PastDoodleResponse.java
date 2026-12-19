package com.example.demo.Models;

public record PastDoodleResponse(
        Integer payloadId,
        String backgroundColor,
        String bitmapHash,
        String updatedByUser,
        Long createdAt
) {
    public static PastDoodleResponse from(Payload payload) {
        return new PastDoodleResponse(
                payload.getPayloadId(),
                payload.getBackgroundColor(),
                payload.getBitmapHash(),
                payload.getUpdatedByUser(),
                payload.getCreatedAt() != null ? payload.getCreatedAt().toEpochMilli() : null
        );
    }
}
