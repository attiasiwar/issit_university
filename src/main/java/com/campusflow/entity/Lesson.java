package com.campusflow.entity;



public record Lesson(int id, int courseId, int day, String start, String end, String room,
                     String courseName, String className, String teacherName) {
}
