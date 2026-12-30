package com.fati.alert_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class MoneyListener {

    private static final Logger log = LoggerFactory.getLogger(MoneyListener.class);

    @KafkaListener(topics = "money-events", groupId = "alert-service")
    public void onMessage(String message) {
        log.info("ALERT: {}", message);
    }
}
