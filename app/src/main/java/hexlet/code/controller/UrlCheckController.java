package hexlet.code.controller;

import io.javalin.http.Context;

import kong.unirest.core.HttpResponse;
import kong.unirest.core.Unirest;

import hexlet.code.repository.UrlRepository;
import java.sql.SQLException;


public class UrlCheckController {

    public static void create(Context ctx) throws SQLException {

        var id = ctx.pathParamAsClass("id", Long.class).get();

        var url = UrlRepository.find(id).get().getName();

        System.out.println("Нажата кнопка Запустить проверку ... " + url);

        HttpResponse<String> response = Unirest.get(url)
                .header("Content-Type", "text/html; charset=utf-8")
                .asString();

        System.out.println(response.getBody());

    }

}
