package com.example.demo.Models;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Table(name = "payload", indexes = @Index(name = "idx_payload_room", columnList = "room_id, payload_id"))
public class Payload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payload_id", nullable = false)
    private Integer payloadId;

    @Column(name = "background_color", nullable = false)
    @Builder.Default
    private String backgroundColor = "#FFFFFF";

    @Column(name = "bitmap_hash")
    private String bitmapHash;

    @Column(name = "updated_by_user", nullable = false, columnDefinition = "varchar(255) not null default 'user123'")
    @Builder.Default
    private String updatedByUser = "user123";

    @Column(name = "created_at")
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Room room;
}
