package com.residencecare.model;

import java.sql.Timestamp;

public record HistoryEntry(Timestamp changedAt, String statusName, String updatedBy, String note) {
}
