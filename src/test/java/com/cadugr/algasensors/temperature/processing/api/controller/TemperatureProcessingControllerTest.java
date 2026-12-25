package com.cadugr.algasensors.temperature.processing.api.controller;

import com.cadugr.algasensors.temperature.processing.api.model.TemperatureLogOutput;
import io.hypersistence.tsid.TSID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TemperatureProcessingController.class)
class TemperatureProcessingControllerTest {

    private static final String URL = "/api/sensors/{sensorId}/temperatures/data";
    private static final String SENSOR_ID = "0SMA7Z97FMWMZ";
    private static final String EXCHANGE = "temperature-processing.temperature-received.v1.e";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @ParameterizedTest
    @ValueSource(strings = {"23.5", "-10", "0"})
    void shouldPublishValidTemperature(String input) throws Exception {
        mockMvc.perform(post(URL, SENSOR_ID).contentType(MediaType.TEXT_PLAIN).content(input))
                .andExpect(status().isOk());

        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<MessagePostProcessor> postProcessor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(eq(EXCHANGE), eq(""), payload.capture(), postProcessor.capture());
        assertThat(payload.getValue()).isInstanceOfSatisfying(TemperatureLogOutput.class, log -> {
            assertThat(log.getId()).isNotNull();
            assertThat(log.getSensorId()).isEqualTo(TSID.from(SENSOR_ID));
            assertThat(log.getValue()).isEqualTo(Double.parseDouble(input));
            assertThat(log.getRegisteredAt()).isNotNull();
        });

        Message message = postProcessor.getValue().postProcessMessage(new Message(new byte[0]));
        String sensorIdHeader = message.getMessageProperties().getHeader("sensorId");
        assertThat(sensorIdHeader).isEqualTo(SENSOR_ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "abc", "NaN", "Infinity", "-Infinity", "1e999"})
    void shouldRejectInvalidTemperature(String input) throws Exception {
        mockMvc.perform(post(URL, SENSOR_ID).contentType(MediaType.TEXT_PLAIN).content(input))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void shouldRejectInvalidSensorId() throws Exception {
        mockMvc.perform(post(URL, "xyz").contentType(MediaType.TEXT_PLAIN).content("23.5"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(rabbitTemplate);
    }
}
