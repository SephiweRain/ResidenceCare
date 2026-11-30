package com.residencecare.service;

/** A problem the user can fix (bad input, not allowed, etc.). The message is shown in a dialog. */
public class ServiceException extends Exception {
    public ServiceException(String message) {
        super(message);
    }
}
