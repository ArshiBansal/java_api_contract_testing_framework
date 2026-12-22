package com.example.apicontract.model;

public record OrderResponse(int id, String status, double total, String currency) {
}
