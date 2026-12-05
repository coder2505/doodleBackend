package com.example.demo.Repository;

import com.example.demo.Models.Room;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    @Transactional
    @Modifying
    @Query(value = "UPDATE room set payload_id = :payloadId where room_id = :roomId",
            nativeQuery = true)
    void updatePayload(@Param("payloadId") int payloadId,
                       @Param("roomId") Long roomId);

}
