package com.example.demo.Models.PostRequests;

import lombok.Data;

@Data
public class UpdateText {

    String payload;
    String color;
    String font;
    String size;
    Long roomCode;

}
