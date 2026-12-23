package com.cadugr.algasensors.temperature.processing.api.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TemperatureProcessingController.class)
class TemperatureProcessingControllerTest {

    private static final String URL = "/api/sensors/{sensorId}/temperatures/data";
    private static final String SENSOR_ID = "0SMA7Z97FMWMZ";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"23.5", "-10", "0"})
    void shouldAcceptValidTemperature(String input) throws Exception {
        mockMvc.perform(post(URL, SENSOR_ID).contentType(MediaType.TEXT_PLAIN).content(input))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "abc", "NaN", "Infinity", "-Infinity", "1e999"})
    void shouldRejectInvalidTemperature(String input) throws Exception {
        mockMvc.perform(post(URL, SENSOR_ID).contentType(MediaType.TEXT_PLAIN).content(input))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectInvalidSensorId() throws Exception {
        mockMvc.perform(post(URL, "xyz").contentType(MediaType.TEXT_PLAIN).content("23.5"))
                .andExpect(status().isBadRequest());
    }
}
