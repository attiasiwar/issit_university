package com.campusflow.entity;

public record Course(int id, String name, Integer teacherId, Integer classId, String teacherName, String className) {
}
