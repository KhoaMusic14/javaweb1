package com.example.studentmanager;

public record Subject(Integer id, String code, String name, int credits, String department, String prerequisite) {
}
