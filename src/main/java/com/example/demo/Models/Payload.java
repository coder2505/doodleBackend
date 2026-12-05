package com.example.demo.Models;

import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Table(name = "payload")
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

    @OneToOne(mappedBy = "payload")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Room room;
}
