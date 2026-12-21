package hexlet.code.controller;

import hexlet.code.dto.BasePage;
import hexlet.code.dto.UrlPage;
import hexlet.code.dto.UrlsPage;
import hexlet.code.model.Url;
import hexlet.code.model.UrlCheck;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;
import hexlet.code.utils.UtilsDateFormat;
import io.javalin.http.Context;
import io.javalin.http.NotFoundResponse;
import java.net.URI;
import java.net.URL;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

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
        for (var url : urlsChecks) {
            var urlId = url.getUrlId();
            var current = result.get(urlId);

            if (current == null) {
                result.put(urlId, url);
            } else {
                var dateCurrent = UtilsDateFormat.parseDate(current.getCreatedAt());
                var dateUrl = UtilsDateFormat.parseDate(url.getCreatedAt());
                if (dateUrl.isAfter(dateCurrent)) {
                    result.put(urlId, url);
                }
            }
        }

        var page = new UrlsPage(urls);
        page.setChecks(result);
        String flash = ctx.consumeSessionAttribute("flash");
        page.setFlash(flash);
        ctx.status(200);
        ctx.render("urls/index.jte", Map.of("page", page));
    }

    public static void create(Context ctx) throws SQLException {
        var inputUrl = ctx.formParam("url");
        URL url = null;
        try {
            url = new URI(inputUrl).toURL();
        } catch (Exception e) {
            var page = new BasePage();
            page.setFlash("Некорректный URL");
            ctx.status(422);
            ctx.render("index.jte", Map.of("page", page));
            return;
        }

        var port = url.getPort() == -1 ? "" : ":" + url.getPort();
        var urlName = url.getProtocol() + "://" + url.getHost() + port;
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
    }

    public static void show(Context ctx) throws SQLException {
        var id = ctx.pathParamAsClass("id", Long.class).get();

        var url =
                UrlRepository.find(id)
                        .orElseThrow(() ->
                                new NotFoundResponse("Entity with id = " + id + " not found"));
        var page = new UrlPage(url);
        var checks = UrlCheckRepository.findAll(id);

        page.setChecks(checks);

        String flash = ctx.consumeSessionAttribute("flash");
        page.setFlash(flash);
        ctx.render("urls/show.jte", Map.of("page", page));
    }
}
