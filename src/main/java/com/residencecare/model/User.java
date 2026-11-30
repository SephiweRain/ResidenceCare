package com.residencecare.model;

public record User(int id, String fullName, String email, int roleId, String roleName,
                   Integer roomId, String roomLabel, boolean active) {
    @Override
    public String toString() {
        return fullName;
    }
}
