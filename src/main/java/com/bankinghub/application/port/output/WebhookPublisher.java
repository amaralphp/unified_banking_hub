package com.bankinghub.application.port.output;

import com.bankinghub.application.event.WebhookEvent;
import reactor.core.publisher.Mono;

public interface WebhookPublisher {

    Mono<Void> publish(WebhookEvent event);
}
