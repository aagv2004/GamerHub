package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.service.Administration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AdminWebTest {
    @Test
    void rejectsInvalidPageBeforeLoadingDashboard() {
        var administration = mock(Administration.class);
        var controller = new AdminWeb(administration);

        var error = assertThrows(ResponseStatusException.class,
            () -> controller.dashboard(0, -1, () -> "admin@gamerhub.test", new ExtendedModelMap()));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(administration);
    }
}
