package com.eeit.hrms.attendance.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.eeit.hrms.attendance.dto.CardPunchRequest;
import com.eeit.hrms.attendance.service.AttendanceService;

class CardReaderApiControllerTest {
    @Test
    void rejectsRequestWhenServerKeyIsNotConfigured() {
        AttendanceService service = mock(AttendanceService.class);
        CardReaderApiController controller = new CardReaderApiController(service, " ");
        var response = controller.punch("supplied", new CardPunchRequest());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsWrongKey() {
        AttendanceService service = mock(AttendanceService.class);
        CardReaderApiController controller = new CardReaderApiController(service, "expected-key");
        var response = controller.punch("wrong-key", new CardPunchRequest());
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verifyNoInteractions(service);
    }
}
