package hexlet.code;

import static org.assertj.core.api.Assertions.assertThat;

import hexlet.code.dto.BasePage;
import hexlet.code.model.UrlCheck;
import hexlet.code.repository.BaseRepository;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;
import hexlet.code.utils.UtilsDateFormat;
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import io.javalin.testtools.TestConfig;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.stream.Collectors;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

class AppTest {

    private static Path getFixturePath(String fileName) {
        return Paths.get("src", "test", "resources", "fixtures", fileName)
                .toAbsolutePath()
                .normalize();
    }

    private static String readFixture(String fileName) throws IOException {
        var path = getFixturePath(fileName);
        return Files.readString(path).trim();
    }

    private static final TestConfig FOLLOW_REDIRECTS =
            new TestConfig(
                    true,
                    true,
                    HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build());

    private static Javalin app;
    private static MockWebServer mockServer;

    @BeforeEach
    final void setUp() throws IOException, SQLException {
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
                });
    }

    @Test
    void testUrlsPage() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var response = client.get("/urls");
                    assertThat(response.code()).isEqualTo(200);
                });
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
                });
    }

    @Test
    void testInvalidUrl() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var requestBody = "url=ya.ru";
                    var response = client.post("/urls", requestBody);
                    assertThat(response.code()).isEqualTo(422);
                    assertThat(response.body().string()).contains("Некорректный URL");
                });
    }

    @Test
    void testUrlPage() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var response = client.get("/urls/1");
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string()).contains("https://ru.hexlet.io");
                });
    }

    @Test
    void testUrlNotFound() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var response = client.get("/urls/9999999");
                    assertThat(response.code()).isEqualTo(404);
                });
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
                    var check =
                            new UrlCheck(
                                    200,
                                    "Хекслет — онлайн-школа программирования и IT-курсы",
                                    "Онлайн-школа программирования.",
                                    "Стажировка и помощь в трудоустройстве.");
                    check.setUrlId(1L);
                    UrlCheckRepository.save(check);
                    var response = client.get("/urls/1");
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string())
                            .contains("Стажировка и помощь в трудоустройстве.");
                });
    }

    @Test
    void testUrlCheck() {
        var baseUrl = mockServer.url("/").toString();
        JavalinTest.test(
                app,
                (server, client) -> {
                    client.post("/", "url=" + baseUrl);
                    client.post("/urls/1/checks");
                    var pageResponse = client.get("/urls/1");
                    assertThat(pageResponse.code()).isEqualTo(200);
                    assertThat(pageResponse.body().string())
                            .contains("Хекслет — онлайн-школа программирования и IT-курсы");
                    var checks = UrlCheckRepository.getEntities();
                    var lastCheck = checks.get(checks.size() - 1);
                    assertThat(lastCheck.getUrlId()).isEqualTo(1L);
                    assertThat(lastCheck.getStatusCode()).isEqualTo(200);
                    assertThat(lastCheck.getTitle())
                            .isEqualTo("Хекслет — онлайн-школа программирования и IT-курсы");
                    assertThat(lastCheck.getDescription())
                            .isEqualTo(
                                    "Онлайн-школа программирования."
                                            + " 4500+ выпускников, 80% находят работу. "
                                            + "Профессии и курсы с нуля: Python, Frontend, Java, DevOps, QA."
                                            + " Стажировка и помощь в трудоустройстве.");
                });
    }

    @Test
    void testUrlCheckError() {
        var baseUrl = mockServer.url("/").toString();
        JavalinTest.test(
                app,
                (server, client) -> {
                    client.post("/", "url=" + baseUrl);
                    client.post("/urls/2/checks");
                    var pageResponse = client.get("/urls/2");
                    assertThat(pageResponse.code()).isEqualTo(200);
                    assertThat(pageResponse.body().string())
                            .contains("Произошла ошибка при проверке");
                });
    }

    @Test
    void testParseValidDate() {
        String input = "13/12/2026 15:30";
        LocalDateTime expected = LocalDateTime.of(2026, 12, 13, 15, 30);
        LocalDateTime actual = UtilsDateFormat.parseDate(input);
        assertThat(expected).isEqualTo(actual);
    }

    @Test
    void testLastRecordDateAfter() throws IOException {

        String html = readFixture("hexlet.html");
            mockServer.enqueue(new MockResponse.Builder()
                    .body(html)
                    .build()
            );
            mockServer.enqueue(new MockResponse.Builder()
                    .body("ok")
                    .build()
            );

        String baseUrl = mockServer.url("/").toString().replaceAll("/$", "");

        JavalinTest.test(
                app,
                FOLLOW_REDIRECTS,
                (server, client) -> {
                    var addUrl = client.post("/urls", "url=" + baseUrl);
                    assertThat(addUrl.code()).isEqualTo(200);
                    URL url;
                    try {
                        url = new URI(baseUrl).toURL();
                    } catch (Exception e) {
                        throw new Exception("Не удалось распарсить url");
                    }
                    var port = url.getPort() == -1 ? "" : ":" + url.getPort();
                    var urlName = url.getProtocol() + "://" + url.getHost() + port;
                    var foundUrl = UrlRepository.find(urlName);
                    var urlId = foundUrl.get().getId();
                    var checkUrl = client.post("/urls/" + urlId + "/checks");
                    assertThat(checkUrl.code()).isEqualTo(200);
                    assertThat(checkUrl.body().string()).contains(urlName);
                    assertThat(checkUrl.body().string()).contains("Онлайн-школа программирования Хекслет");
                    assertThat(checkUrl.body().string()).contains("Хекслет — онлайн-школа программирования и IT-курсы&gt;ffsdfs");
                    assertThat(checkUrl.body().string())
                            .contains(
                                    LocalDateTime.now()
                                            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                });
    }
}
