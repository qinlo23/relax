package com.relax.owl.common.mq.provider.rabbitmq;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class RabbitMqConfigTest {

    @Test
    void messageConverterUsesJacksonJson() {
        var config = new RabbitMqConfig();
        assertInstanceOf(JacksonJsonMessageConverter.class, config.messageConverter());
    }
}
