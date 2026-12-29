package com.aditya.supportdesk.ticket.service;

public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException(String email) {
        super("Email " + email + " is already registered");
    }
}
