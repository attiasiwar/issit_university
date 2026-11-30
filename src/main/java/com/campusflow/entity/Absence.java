package com.campusflow.entity;

public record Absence(int id, int studentId, int courseId, String studentName, String courseName, java.time.LocalDate date, String status, String reason) {
}
