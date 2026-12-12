package hexlet.code.controller;

import hexlet.code.model.UrlCheck;
import hexlet.code.repository.UrlCheckRepository;
import io.javalin.http.Context;
import io.javalin.http.NotFoundResponse;

import hexlet.code.dto.UrlPage;
import hexlet.code.dto.UrlsPage;
import hexlet.code.dto.BasePage;
import hexlet.code.model.Url;
import hexlet.code.repository.UrlRepository;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import java.net.URI;
import java.net.URL;

public class UrlsController {
    public static void root(Context ctx) {
        var page = new BasePage();
        String flash = ctx.consumeSessionAttribute("flash");
        page.setFlash(flash);
        ctx.render("index.jte", Map.of("page", page));
    }


    public static void index(Context ctx) throws SQLException {
        var urls = UrlRepository.getEntities();
        var urlsChecks = UrlCheckRepository.getEntities();

        var result = new HashMap<Long, UrlCheck>();

        for (var urlID: urlsChecks.keySet()) {
            var check = urlsChecks.get(urlID);
            var currentCheck = result.get(urlID);
            if (currentCheck == null) {
                result.put(urlID, check);
            } else {
                var date1 = parseDate(check.getCreatedAt());
                var date2 = parseDate(currentCheck.getCreatedAt());
                if (date1.isAfter(date2)) {
                    result.put(urlID, check);
                } else {
                    result.put(urlID, currentCheck);
                }
            }
        }

        if (!result.isEmpty()) {
            System.out.println(result.values());
            result.values().forEach(url -> {
                System.out.println(url.getTitle() + " " + url.getCreatedAt());
            });
        }

        var page = new UrlsPage(urls);
        page.setChecks(result);
        String flash = ctx.consumeSessionAttribute("flash");
        page.setFlash(flash);
        ctx.status(200);
        ctx.render("urls/index.jte", Map.of("page", page));
    }

    private static LocalDateTime parseDate(String date) {
        var formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        return  LocalDateTime.parse(date, formatter);
    }
    
    public static void create(Context ctx) {
        var name = ctx.formParam("url");

        try {
            URI uri = URI.create(name);
            URL url = uri.toURL();
            var urlName = url.getProtocol() + "://" + url.getHost();

            var foundUrl = UrlRepository.find(urlName);

            if (foundUrl.isPresent()) {
                ctx.sessionAttribute("flash", "Страница уже существует");
                ctx.redirect("/urls/" + foundUrl.get().getId());
                return;
            }

            var urlSave = new Url(urlName);
            UrlRepository.save(urlSave);
            ctx.sessionAttribute("flash", "Страница успешно добавлена");
            ctx.redirect("/urls/" + urlSave.getId());
        } catch (Exception e) {
            var page = new BasePage();
            page.setFlash("Некорректный URL");
            ctx.status(422);
            ctx.render("index.jte", Map.of("page", page));
        }
    }

    public static void show(Context ctx) throws SQLException {
        var id = ctx.pathParamAsClass("id", Long.class).get();

        var url = UrlRepository.find(id)
                .orElseThrow(
                        () -> new NotFoundResponse(
                                "Entity with id = " + id + " not found"));
        var page = new UrlPage(url);
        var checks = UrlCheckRepository.findAll(id);

        if (checks.isPresent()) {
            page.setChecks(checks.get());
        }
        String flash = ctx.consumeSessionAttribute("flash");
        page.setFlash(flash);
        ctx.render("urls/show.jte", Map.of("page", page));
    }
}
