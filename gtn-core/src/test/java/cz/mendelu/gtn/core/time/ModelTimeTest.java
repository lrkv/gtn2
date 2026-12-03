package cz.mendelu.gtn.core.time;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelTimeTest {

    @Test
    void parsesHjopFormat() {
        assertEquals(8 * 3600 + 5 * 60 + 7, ModelTime.parse("8:05:07"));
        assertEquals(12 * 3600 + 30 * 60, ModelTime.parse("12:30"));
    }

    @Test
    void rejectsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> ModelTime.parse("8"));
        assertThrows(IllegalArgumentException.class, () -> ModelTime.parse("8:61"));
    }

    @Test
    void formatsWithinDay() {
        assertEquals("8:05:07", ModelTime.format(8 * 3600 + 5 * 60 + 7));
        assertEquals("0:10:00", ModelTime.format(ModelTime.DAY + 600));
    }
}
