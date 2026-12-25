package com.cadugr.algasensors.temperature.processing.infrastructure.rabbitmq;

import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Map;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig
class RabbitMQConfigTest {

    @Autowired
    private Channel channel;

    @Test
    void shouldDeclareDurableFanoutExchangeOnStartup() throws Exception {
        verify(channel).exchangeDeclare(
                "temperature-processing.temperature-received.v1.e", "fanout", true, false, false, Map.of());
    }

    @Configuration
    @Import({RabbitMQConfig.class, RabbitMQInitializer.class})
    static class TestConfig {

        @Bean
        Channel channel() {
            return mock(Channel.class);
        }

        @Bean
        ConnectionFactory connectionFactory(Channel channel) {
            Connection connection = mock(Connection.class);
            when(connection.createChannel(anyBoolean())).thenReturn(channel);

            ConnectionFactory connectionFactory = mock(ConnectionFactory.class);
            when(connectionFactory.createConnection()).thenReturn(connection);
            return connectionFactory;
        }
    }
}
