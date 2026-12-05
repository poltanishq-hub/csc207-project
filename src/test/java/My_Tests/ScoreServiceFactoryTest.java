package My_Tests;


import com.example.score.ScoreService;
import com.example.score.ScoreServiceFactory;
import com.example.score.ScoreServiceImplementation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ScoreServiceFactoryTest {

    @Test
    void factoryShouldReturnScoreServiceImplementation() {

        ScoreService service =
                ScoreServiceFactory.getScoreService();

        assertNotNull(service);

        assertInstanceOf(
                ScoreServiceImplementation.class,
                service
        );
    }
}
