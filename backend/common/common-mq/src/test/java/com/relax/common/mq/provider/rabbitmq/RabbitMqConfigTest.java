package com.relax.common.mq.provider.rabbitmq;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

class RabbitMqConfigTest {

    @Test
    void messageConverterUsesJacksonJson() {
        var config = new RabbitMqConfig();
        assertInstanceOf(JacksonJsonMessageConverter.class, config.messageConverter());
    }
}
