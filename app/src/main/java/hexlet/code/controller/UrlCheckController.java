package hexlet.code.controller;

import hexlet.code.model.UrlCheck;
import hexlet.code.repository.UrlCheckRepository;
import io.javalin.http.Context;

import kong.unirest.core.HttpResponse;
import kong.unirest.core.Unirest;

import hexlet.code.repository.UrlRepository;
import org.jsoup.Jsoup;

import java.sql.SQLException;


public class UrlCheckController {

    public static void create(Context ctx) throws SQLException {

        var id = ctx.pathParamAsClass("id", Long.class).get();
        var url = UrlRepository.find(id).get();
        var urlName = url.getName();

        try {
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
            String description = null;
            var metaTags = doc.select("meta");
            for (var meta: metaTags) {
                if (meta.attr("name").equals("description")) {
                    description = meta.attr("content");
                }
            }
            UrlCheck check = new UrlCheck(status, title, h1, description);
            check.setUrlId(url.getId());
            UrlCheckRepository.save(check);
            ctx.sessionAttribute("flash", "Страница успешно проверена");
            ctx.redirect("/urls/" + id);
        } catch (Exception error) {
            ctx.sessionAttribute("flash", "Произошла ошибка при проверке");
            ctx.redirect("/urls/" + id);
        }
    }

}
