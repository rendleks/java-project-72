package hexlet.code.utils;

import kong.unirest.core.HttpResponse;
import kong.unirest.core.Unirest;
import org.jsoup.Jsoup;

public class Parser {
    private String name;

    public Parser(String name) {
        this.name = name;
    }

    public Map<String, String> parse(name) {
        HttpResponse<String> response = Unirest.get(name)
                .header("Content-Type", "text/html; charset=utf-8")
                .asString();
        var body = response.getBody();
        var doc = Jsoup.parse(body, name);
        var status = response.getStatus();
        if (status >= 400) {
            throw new Exception("Статус: " + status);
        }
        var title = doc.title();
        var h1 = doc.select("h1").text();
        String description = null;
        var metaTags = doc.select("meta");
        for (var meta: metaTags) {
            if (meta.attr("name").equals("description")) {
                description = meta.attr("content");
            }
        }
    }
}
