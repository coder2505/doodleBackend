package com.example.demo.Services;

import com.example.demo.Models.Payload;
import com.example.demo.Repository.PayloadRepository;
import com.example.demo.Repository.RoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class DoodleHistoryService {

    public static final int MAX_PAST_DOODLES = 5;
    private static final int MAX_DOODLES_PER_ROOM = MAX_PAST_DOODLES + 1;

    private final RoomRepository roomRepository;
    private final PayloadRepository payloadRepository;

    public DoodleHistoryService(RoomRepository roomRepository, PayloadRepository payloadRepository) {
        this.roomRepository = roomRepository;
        this.payloadRepository = payloadRepository;
    }

    @Transactional
    public List<String> saveDoodle(Long roomId, String backgroundColor, String bitmapHash, String updatedByUser) {
        roomRepository.lockRoom(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "roomId does not exist"));

        Payload saved = payloadRepository.saveAndFlush(Payload.builder()
                .room(roomRepository.getReferenceById(roomId))
                .backgroundColor(backgroundColor)
                .bitmapHash(bitmapHash)
                .updatedByUser(updatedByUser)
                .createdAt(Instant.now())
                .build());
        roomRepository.updatePayload(saved.getPayloadId(), roomId);

        List<Payload> expired = payloadRepository.findOlderThanNewest(roomId, MAX_DOODLES_PER_ROOM);
        if (expired.isEmpty()) {
            return List.of();
        }
        payloadRepository.deleteAllByIdInBatch(expired.stream().map(Payload::getPayloadId).toList());
        return expired.stream().map(Payload::getBitmapHash).filter(Objects::nonNull).toList();
    }

    @Transactional(readOnly = true)
    public List<Payload> getPastDoodles(Long roomId) {
        return payloadRepository.findPastDoodles(roomId, MAX_PAST_DOODLES);
    }
}
