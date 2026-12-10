package com.example.demo.Repository;

import com.example.demo.Models.Payload;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PayloadRepository extends JpaRepository<Payload, Integer> {

    @Transactional
    @Modifying
    @Query(value = "UPDATE payload SET background_color = :backgroundColor, bitmap_hash = :bitmapHash, updated_by_user = :updatedByUser WHERE payload_id = :payloadId",
            nativeQuery = true)
    void updatePayload(@Param("backgroundColor") String backgroundColor,
                       @Param("bitmapHash") String bitmapHash,
                       @Param("updatedByUser") String updatedByUser,
                       @Param("payloadId") int payloadId);
}
