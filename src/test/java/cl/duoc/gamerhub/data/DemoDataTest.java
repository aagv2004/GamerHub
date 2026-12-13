package cl.duoc.gamerhub.data;

import cl.duoc.gamerhub.repository.EventRepository;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class DemoDataTest {
    @Test
    void keepsExistingCatalogOnStartup() {
        var events = mock(EventRepository.class);
        when(events.count()).thenReturn(1L);

        new DemoData(events).run();

        verify(events).count();
        verifyNoMoreInteractions(events);
    }
}
