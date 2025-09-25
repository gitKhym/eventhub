package au.edu.rmit.sept.webapp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class WebappApplicationTest {

    @Test
    void contextLoads() {
        // This test will fail if the Spring application context cannot start
    }

    @Test
    void main_shouldRunWithoutException() {
        // Local to this run only
        WebappApplication.main(new String[] { "--spring.main.web-application-type=none" });
    }

}