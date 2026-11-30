package com.campusflow.entity;



public record Grade(int id, int studentId, int courseId, String studentName, String courseName,
                    String type, double score) {
}
