package org.redfeather.event;

import org.redfeather.kafka.UserEventProducer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class UserEventListener {

    private final UserEventProducer userEventProducer;

    public UserEventListener(
            UserEventProducer userEventProducer
    ) {
        this.userEventProducer = userEventProducer;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(UserEvent event) {
        userEventProducer.send(event);
    }

}
