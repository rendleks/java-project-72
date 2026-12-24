package hexlet.code;

import static org.assertj.core.api.Assertions.assertThat;

import hexlet.code.model.Url;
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
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
                    var url = "https://www.example.com";
                    var response = client.post("/urls", "url=" + url);
                    assertThat(response.code()).isEqualTo(200);
                    assertThat(response.body().string()).contains(url);
                    var createdUrl = UrlRepository.find(url).orElseThrow();
                    assertThat(createdUrl.getName()).isEqualTo(url);
                    var request = client.get("/urls/" + createdUrl.getId());
                    assertThat(request.code()).isEqualTo(200);
                    assertThat(request.body().string()).contains(url);
                });
    }

    @Test
    void testUrlExists() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    var url = "https://exists.test";
                    client.post("/urls", "url=" + url);
                    client.post("/urls", "url=" + url);
                    var doubleCheck =
                            UrlRepository.getEntities().stream()
                                    .filter(row -> row.getName().contains(url))
                                    .count();
                    assertThat(doubleCheck).isEqualTo(1);
                    var createdUrl = UrlRepository.find(url).orElseThrow();
                    assertThat(createdUrl.getName()).isEqualTo(url);
                    assertThat(createdUrl.getName()).isEqualTo(url);
                    var request = client.get("/urls/" + createdUrl.getId());
                    assertThat(request.code()).isEqualTo(200);
                    assertThat(request.body().string()).contains("Страница уже существует");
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
                    var urlId = UrlRepository.find("https://ru.hexlet.io").orElseThrow().getId();
                    var response = client.get("/urls/" + urlId);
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
    void testUrlCheckPage() throws IOException {
        String html = readFixture("test.html");
        mockServer.enqueue(new MockResponse.Builder().body(html).build());

        String baseUrl = mockServer.url("/").toString().replaceAll("/$", "");
        JavalinTest.test(
                app,
                (server, client) -> {
                    var addUrl = client.post("/urls", "url=" + baseUrl);
                    assertThat(addUrl.code()).isEqualTo(302);
                    var urlId = UrlRepository.find(baseUrl).orElseThrow().getId();
                    var checkUrl = client.post("/urls/" + urlId + "/checks");
                    assertThat(checkUrl.code()).isEqualTo(302);
                    var check = UrlCheckRepository.findAll(urlId).getLast();
                    assertThat(check.getStatusCode()).isEqualTo(200);
                    assertThat(check.getTitle()).isEqualTo("Тестовый заголовок страницы");
                    assertThat(check.getDescription())
                            .isEqualTo("Тестовое описание страницы для проверки парсера.");
                    assertThat(check.getH1()).isEqualTo("Главный заголовок H1");
                });
    }

    @Test
    void testUrlCheckError() {
        JavalinTest.test(
                app,
                (server, client) -> {
                    String wrongUrl = "http://wrong.test";
                    UrlRepository.save(new Url(wrongUrl));
                    var urlId = UrlRepository.find(wrongUrl).orElseThrow().getId();
                    client.post("/urls/" + urlId + "/checks");
                    var urlPage = client.get("/urls/" + urlId);
                    assertThat(urlPage.body().string()).contains("Произошла ошибка при проверке");
                });
    }

    @Test
    void testLastRecordDateAfter() throws IOException {
        String html = readFixture("hexlet.html");
        mockServer.enqueue(new MockResponse.Builder().body(html).build());

        String baseUrl = mockServer.url("/").toString().replaceAll("/$", "");

        JavalinTest.test(
                app,
                FOLLOW_REDIRECTS,
                (server, client) -> {
                    var addUrl = client.post("/urls", "url=" + baseUrl);
                    assertThat(addUrl.code()).isEqualTo(200);
                    var urlId = UrlRepository.find(baseUrl).orElseThrow().getId();
                    var checkUrl = client.post("/urls/" + urlId + "/checks");
                    assertThat(checkUrl.code()).isEqualTo(200);
                    String body = checkUrl.body().string();
                    assertThat(body).contains(baseUrl);
                    assertThat(body).contains("Онлайн-школа программирования Хекслет");
                    assertThat(body)
                            .contains(
                                    "Хекслет — онлайн-школа программирования и IT-курсы&gt;ffsdfs");
                    assertThat(body)
                            .contains(
                                    LocalDateTime.now()
                                            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                });
    }

    @Test
    void testGetPort() {
        var testApp = new App();
        assertThat(testApp.getPort()).isEqualTo(7070);
    }

    @Test
    void testParseValidDate() {
        String input = "13/12/2026 15:30";
        LocalDateTime expected = LocalDateTime.of(2026, 12, 13, 15, 30);
        LocalDateTime actual = UtilsDateFormat.parseDate(input);
        assertThat(expected).isEqualTo(actual);
    }
}
