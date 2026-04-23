package com.goodee.b2b.security;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserSessionControlService {

    private final SessionRegistry sessionRegistry;
    private final
    UserSessionIndex userSessionIndex;
    private final SimpMessagingTemplate messagingTemplate;

    public void expireUserSessions(String email){

        Object principal = userSessionIndex.getPrincipal(email);
        if(principal == null) return;

        List<SessionInformation> sessions = sessionRegistry.getAllSessions(principal, false);
        if(sessions == null || sessions.isEmpty()) return;

        for(SessionInformation session : sessions){
            session.expireNow();
        }

        messagingTemplate.convertAndSendToUser(
                email,
                "/queue/force-reload",
                Map.of("type", "FORCE_RELOAD")
        );
    }

}
