package com.example.demo.Repository;

import com.example.demo.Models.User;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    @Query(value = "select u.user_name from users u join user_room ur on ur.user_id " +
            "=u.user_id where ur.room_id = :room_id", nativeQuery = true)
    List<String> memberNames(Long room_id);

    @Transactional
    @Modifying
    @Query(value = "UPDATE users SET fcm_token = :fcmToken WHERE user_id = :userId", nativeQuery = true)
    void updateFcmToken(@Param("userId") UUID userId, @Param("fcmToken") String fcmToken);

}
