package hexlet.code;

import static org.assertj.core.api.Assertions.assertThat;

import hexlet.code.controller.UrlsController;
import hexlet.code.model.UrlCheck;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import io.javalin.testtools.TestConfig;

import java.net.http.HttpClient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.stream.Collectors;


import hexlet.code.repository.BaseRepository;
import lombok.ToString;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import okhttp3.HttpUrl;
import org.junit.jupiter.api.*;

class AppTest {

    private static final TestConfig FOLLOW_REDIRECTS =
            new TestConfig(
                    true,
                    true,
                    HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build());

    private static Javalin app;
    private static MockWebServer mockServer;

    @BeforeEach
    final void setUp() throws  IOException, SQLException {
        app = App.getApp();
        runScript("truncate.sql");
        runScript("seed-test-db.sql");
    }

    @BeforeAll
    static void beforeAll() throws IOException {
        mockServer = new MockWebServer();
        mockServer.start();
    }

    @AfterAll
    static void afterAll() {
        mockServer.close();
    }


    private static void runScript(String fileName) throws IOException, SQLException {
        var inputStream = AppTest.class.getClassLoader().getResourceAsStream(fileName);
        String sql;
        try (var reader =
                new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            sql = reader.lines().collect(Collectors.joining("\n"));
        }
        try (var connection = BaseRepository.dataSource.getConnection();
             var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    @Test
    void testMainPage() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var response = client.get("/");
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string()).contains("Анализатор страниц");
                }
        );
    }

    @Test
    void testUrlsPage() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var response = client.get("/urls");
                    assertThat(response.code()).isEqualTo(200);
                }
        );
    }

    @Test
    void testCreateUrl() {
        JavalinTest.test(
                app,
                FOLLOW_REDIRECTS,
                (server, client) -> {
                    var requestBody = "url=https://www.example.com";
                    var response = client.post("/urls", requestBody);
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string()).contains("https://www.example.com");
                });
    }

    @Test
    void testUrlExists() {
        JavalinTest.test(
                app,
                FOLLOW_REDIRECTS,
                (server, client) -> {
                    var requestBody = "url=https://ru.hexlet.io";
                    var response = client.post("/urls", requestBody);
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string()).contains("https://ru.hexlet.io");
                }
        );
    }

    @Test
    void  testInvalidUrl() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var requestBody = "url=ya.ru";
                    var response = client.post("/urls", requestBody);
                    assertThat(response.code()).isEqualTo(422);
                    assertThat(response.body().string()).contains("Некорректный URL");
                }
        );
    }

    @Test
    void testUrlPage() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var response = client.get("/urls/1");
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string()).contains("https://ru.hexlet.io");
                }
        );
    }

    @Test
    void testUrlNotFound() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var response = client.get("/urls/9999999");
                    assertThat(response.code()).isEqualTo(404);
                }
        );
    }

    @Test
    void testGetPort() {
        var testApp = new App();
        assertThat(testApp.getPort()).isEqualTo(7070);
    }

    @Test
    void testUrlCheckPage() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var check = new UrlCheck(
                            200,
                            "Хекслет — онлайн-школа программирования и IT-курсы",
                            "Онлайн-школа программирования.",
                            "Стажировка и помощь в трудоустройстве."
                    );
                    check.setUrlId(1L);
                    UrlCheckRepository.save(check);
                    var response = client.get("/urls/1");
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string()).contains("Стажировка и помощь в трудоустройстве.");
                }
        );
    }

    @Test
    void testUrlCheck() {
        var baseUrl = mockServer.url("/").toString();
        JavalinTest.test(app, (server, client) -> {
            client.post("/", "url=" + baseUrl);
            client.post("/urls/1/checks");
            var pageResponse = client.get("/urls/1");
            assertThat(pageResponse.code()).isEqualTo(200);
            assertThat(pageResponse.body().string()).contains("Хекслет — онлайн-школа программирования и IT-курсы");
        });
    }

    @Test
    void testUrlCheckError() {
        var baseUrl = mockServer.url("/").toString();
        JavalinTest.test(app, (server, client) -> {
            client.post("/", "url=" + baseUrl);
            client.post("/urls/2/checks");
            var pageResponse = client.get("/urls/2");
            assertThat(pageResponse.code()).isEqualTo(200);
            assertThat(pageResponse.body().string()).contains("Произошла ошибка при проверке");
        });
    }

    @Test
    void testParseValidDate() {
        String input = "13/12/2026 15:30";
        LocalDateTime expected = LocalDateTime.of(2026, 12, 13, 15, 30);
        LocalDateTime actual = Utils.parseDate(input);
        assertThat(expected).isEqualTo(actual);
    }

    @Test
    void testLastRecordDateAfter() throws  SQLException {
        var check = new UrlCheck(
                200,
                "Хекслет — онлайн-школа программирования и IT-курсы",
                "Онлайн-школа программирования Хекслет",
                "Онлайн-школа программирования. 4500+ выпускников, 80% находят работу. "
                        + "Профессии и курсы с нуля: Python, Frontend, Java, DevOps, QA. Стажировка и помощь в трудоустройстве."
        );
        check.setUrlId(1L);
        UrlCheckRepository.save(check);
        var urlsChecks = UrlCheckRepository.getEntities();
        var result = new HashMap<Long, UrlCheck>();
        for (var url : urlsChecks) {
            var urlId = url.getUrlId();
            var current = result.get(urlId);
            if (current == null) {
                result.put(urlId, url);
            } else {
                var dateCurrent = Utils.parseDate(current.getCreatedAt());
                var dateUrl = Utils.parseDate(url.getCreatedAt());
                if (dateUrl.isAfter(dateCurrent)) {
                    result.put(urlId, url);
                }
            }
            assertThat(result.get(1L).getUrlId()).isEqualTo(1L);
            assertThat(result.get(1L).getId()).isEqualTo(2L);
            assertThat(result.get(1L).getTitle()).isEqualTo("Хекслет — онлайн-школа программирования и IT-курсы");
        }

    }

}
