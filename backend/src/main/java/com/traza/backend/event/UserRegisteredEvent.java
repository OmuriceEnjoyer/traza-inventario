package com.traza.backend.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class UserRegisteredEvent extends ApplicationEvent {
    private final String email;
    private final String firstName;
    private final String empresaNombre;

    public UserRegisteredEvent(Object source, String email, String firstName, String empresaNombre) {
        super(source);
        this.email = email;
        this.firstName = firstName;
        this.empresaNombre = empresaNombre;
    }
}
