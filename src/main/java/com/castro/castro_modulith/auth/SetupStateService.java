package com.castro.castro_modulith.auth;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class SetupStateService {

    private final UserRepository userRepository;
    // AtomicBoolean so that single-user is not hit with this page twice because Spring Boot threads
    private final AtomicBoolean initialized = new AtomicBoolean(false);

    public SetupStateService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean isSetupComplete() {
        if (initialized.get()) {
            return true;
        }
        boolean hasUsers = userRepository.count() > 0;
        if (hasUsers) {
            initialized.set(true);
        }
        return hasUsers;
    }

    public void markSetupComplete() {
        initialized.set(true);
    }
}
