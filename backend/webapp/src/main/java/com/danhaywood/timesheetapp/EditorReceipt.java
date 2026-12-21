package com.danhaywood.timesheetapp;

import jakarta.persistence.*;

@Entity
class EditorReceipt {
    @Id @Column(length = 73)
    private String receiptKey;
    @Lob @Column(nullable = false)
    private String requestBody;
    @Lob @Column(nullable = false)
    private String responseBody;

    protected EditorReceipt() {}

    EditorReceipt(String key, String request, String response) {
        receiptKey = key;
        requestBody = request;
        responseBody = response;
    }

    String replay(String request) {
        if (!request.equals(requestBody)) throw new IllegalArgumentException("Operation ID already used");
        return responseBody;
    }
}
