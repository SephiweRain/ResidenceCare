package com.residencecare.model;

import java.sql.Timestamp;

public record Request(int id, String reference, String title, String description,
                      int studentId, String studentName, String roomInfo,
                      int categoryId, String categoryName, int handlerRoleId,
                      int statusId, String statusName,
                      Integer assignedTo, String assignedName, Timestamp createdAt) {
}
