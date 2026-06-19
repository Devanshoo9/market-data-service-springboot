package com.devansh.marketdata.session;

import java.time.Duration;

public interface SessionRegistry {

    void startSession(String username, String token, Duration ttl);

    boolean isCurrentSession(String username, String token);

    void endSession(String username, String token);
}
