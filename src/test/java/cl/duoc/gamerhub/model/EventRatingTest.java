package cl.duoc.gamerhub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventRatingTest {
    @Test
    void replacesPreviousScore() {
        var rating = new EventRating(new Event(), new Account("Ale", "ale@example.test", "hash"), 2);

        rating.setScore(5);

        assertEquals(5, rating.getScore());
    }
}
