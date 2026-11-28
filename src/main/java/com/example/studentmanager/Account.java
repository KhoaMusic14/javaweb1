package com.example.studentmanager;

public record Account(int id, String fullName, String email, String passwordHash, String role) {
}
