package com.example.demo.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {
    private Integer productId;
    private String productName;
    private long price;
    private int quantity;
    private String image;

    public long getSubtotal() {
        return price * quantity;
    }
}
