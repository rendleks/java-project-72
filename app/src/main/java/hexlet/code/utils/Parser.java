package hexlet.code.utils;

import kong.unirest.core.HttpResponse;
import kong.unirest.core.Unirest;
import org.jsoup.Jsoup;

import java.util.Map;


public class Parser {
    private final String name;

    public Parser(String name) {
        this.name = name;
    }

    public Map<String, String> parse(String urlName) throws Exception {
        HttpResponse<String> response = Unirest.get(urlName)
                .header("Content-Type", "text/html; charset=utf-8")
                .asString();
        var body = response.getBody();
        var doc = Jsoup.parse(body, urlName);
        var status = response.getStatus();
        if (status >= 400) {
            throw new Exception("Статус: " + status);
        }
        var title = doc.title();
        var h1 = doc.select("h1").text();
        var description = doc.select("meta[name=description]").text();

        return Map.of(
                "title", title,
                "status", String.valueOf(status),
                "h1", h1,
                "description", description
        );
    }
}
