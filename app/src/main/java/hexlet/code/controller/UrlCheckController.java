package hexlet.code.controller;

import hexlet.code.dto.BasePage;
import hexlet.code.dto.UrlPage;
import hexlet.code.model.UrlCheck;
import hexlet.code.repository.UrlCheckRepository;
import io.javalin.http.Context;

import kong.unirest.core.HttpResponse;
import kong.unirest.core.Unirest;

import hexlet.code.repository.UrlRepository;
import org.jsoup.Jsoup;

import java.net.ConnectException;
import java.net.StandardSocketOptions;
import java.sql.SQLException;
import java.util.Map;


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
            var title = doc.title();
            var h1 = doc.select("h1").text();
            String description = null;
            var metaTags = doc.select("meta");
            for (var meta: metaTags) {
                if (meta.attr("name").equals("description")) {
                    description = meta.attr("content");
                }
            }

            System.out.println("Нажата кнопка Запустить проверку ... " + urlName);
            System.out.println("h1: " + h1);
            System.out.println("status: " + status);
            System.out.println("title: " + title);

            UrlCheck check = new UrlCheck(status, title, h1, description);
            check.setUrlId(url.getId());
            UrlCheckRepository.save(check);

            ctx.redirect("/urls/" + id);
        } catch (Exception error) {
            System.out.println("Ошибка при запуске проверки ...");
            var page = new BasePage();
            page.setFlash("Oшибка проверьте адрес сайта. Error: " + error.getMessage());
            ctx.render("urls/show.jte", Map.of("page", page));
        }
    }

}
