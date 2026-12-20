package hexlet.code.controller;

import hexlet.code.model.UrlCheck;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;
import hexlet.code.utils.Parser;
import io.javalin.http.Context;
import java.sql.SQLException;
import java.util.HashMap;

public class UrlCheckController {

    public static void create(Context ctx) throws SQLException {

        var id = ctx.pathParamAsClass("id", Long.class).get();
        var url = UrlRepository.find(id).get();
        var urlName = url.getName();

        Parser parseUrl = new Parser(urlName);
        var result = new HashMap<String, String>();
        try {
            result.putAll(parseUrl.parse());
            UrlCheck check =
                    new UrlCheck(
                            Integer.valueOf(result.get("status")),
                            result.get("title"),
                            result.get("h1"),
                            result.get("description"));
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
