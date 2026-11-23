package cl.duoc.gamerhub.data;

import cl.duoc.gamerhub.model.Event;
import cl.duoc.gamerhub.repository.EventRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Component
public class DemoData implements CommandLineRunner {
    private final EventRepository events;

    public DemoData(EventRepository events) {
        this.events = events;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (events.count() == 0) {
            events.saveAll(List.of(
                new Event("Nexo competitivo", "Esports", "Santiago", "Av. Demo 1200",
                    LocalDate.now().plusDays(7), "15:00", "Torneo de League of Legends y Valorant, partidas abiertas y una final presencial.",
                    "Comunidad Nexo", "Estacionamiento: disponible. Transporte: metro cercano. Comida: food trucks. Alojamiento: no incluido.", "Equipos y relatores de la comunidad", true),
                new Event("Indie Play", "Indie", "Valparaíso", "Calle Ejemplo 450",
                    LocalDate.now().plusDays(14), "11:00", "Prueba videojuegos independientes, conoce a sus creadores y participa en talleres.",
                    "Colectivo Indie Play", "Estacionamiento: no disponible. Transporte: buses locales. Comida: cafetería. Alojamiento: no incluido.", "Estudios independientes invitados", true),
                new Event("Encuentro retro", "Retro", "Concepción", "Pasaje Virtual 80",
                    LocalDate.now().plusDays(21), "12:30", "Una jornada de consolas clásicas, arcades y juegos de pelea para compartir en comunidad.",
                    "Club Retro", "Estacionamiento: limitado. Transporte: buses locales. Comida: puestos en el recinto. Alojamiento: no incluido.", "Coleccionistas y comunidades retro", false)
            ));
        }
    }
}
