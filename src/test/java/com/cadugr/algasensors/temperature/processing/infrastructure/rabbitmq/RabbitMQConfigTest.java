package com.cadugr.algasensors.temperature.processing.infrastructure.rabbitmq;

import com.cadugr.algasensors.temperature.processing.api.config.jackson.TSIDJacksonConfig;
import com.cadugr.algasensors.temperature.processing.api.model.TemperatureLogOutput;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import io.hypersistence.tsid.TSID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig
class RabbitMQConfigTest {

    @Autowired
    private Channel channel;

    @Autowired
    private MessageConverter messageConverter;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldDeclareDurableFanoutExchangeOnStartup() throws Exception {
        verify(channel).exchangeDeclare(
                "temperature-processing.temperature-received.v1.e", "fanout", true, false, false, Map.of());
    }

    @Test
    void shouldConvertTemperatureLogToJson() throws Exception {
        TemperatureLogOutput temperatureLog = TemperatureLogOutput.builder()
                .id(UUID.fromString("0193f000-0000-7000-8000-000000000001"))
                .sensorId(TSID.from("0SMA7Z97FMWMZ"))
                .registeredAt(OffsetDateTime.parse("2026-01-15T10:30:00Z"))
                .value(23.5)
                .build();

        Message message = messageConverter.toMessage(temperatureLog, new MessageProperties());

        assertThat(message.getMessageProperties().getContentType()).isEqualTo("application/json");
        JsonNode expected = objectMapper.readTree("""
                {
                  "id": "0193f000-0000-7000-8000-000000000001",
                  "sensorId": "0SMA7Z97FMWMZ",
                  "registeredAt": "2026-01-15T10:30:00Z",
                  "value": 23.5
                }
                """);
        assertThat(objectMapper.readTree(message.getBody())).isEqualTo(expected);
    }

    @Configuration
    @ImportAutoConfiguration(JacksonAutoConfiguration.class)
    @Import({RabbitMQConfig.class, RabbitMQInitializer.class, TSIDJacksonConfig.class})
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
