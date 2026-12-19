package com.example.demo.Repository;

import com.example.demo.Models.Payload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PayloadRepository extends JpaRepository<Payload, Integer> {

    @Query(value = "SELECT * FROM payload WHERE room_id = :roomId ORDER BY payload_id DESC OFFSET :keep",
            nativeQuery = true)
    List<Payload> findOlderThanNewest(@Param("roomId") Long roomId, @Param("keep") int keep);

    @Query(value = "SELECT p.* FROM payload p JOIN room r ON r.room_id = p.room_id "
            + "WHERE p.room_id = :roomId AND p.payload_id <> r.payload_id "
            + "ORDER BY p.payload_id DESC LIMIT :limit",
            nativeQuery = true)
    List<Payload> findPastDoodles(@Param("roomId") Long roomId, @Param("limit") int limit);
}
