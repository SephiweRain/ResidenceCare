package com.residencecare.model;

public record Category(int id, String name, String description, int handlerRoleId, String handlerRoleName) {
    @Override
    public String toString() {
        return name;
    }
}
