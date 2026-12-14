package hexlet.code.repository;

import hexlet.code.model.Url;
import hexlet.code.model.UrlCheck;

import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;

public class UrlCheckRepository extends BaseRepository {
    public static void save(UrlCheck url) throws SQLException {
        var sql = "INSERT INTO url_checks ("+
                "status_code, " +
                "title, " +
                "h1, " +
                "description, " +
                "url_id, " +
                "created_at)" +
                " VALUES (?, ?, ?, ?, ?, ?)";
        try (var conn = dataSource.getConnection();
             var preparedStatement = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            var createdAt = LocalDateTime.now();
            var statusCode = url.getStatusCode();
            var title = url.getTitle();
            var h1 = url.getH1();
            var description = url.getDescription();
            var url_id = url.getUrlId();
            preparedStatement.setInt(1, statusCode);
            preparedStatement.setString(2, title);
            preparedStatement.setString(3, h1);
            preparedStatement.setString(4, description);
            preparedStatement.setLong(5, url_id);
            preparedStatement.setTimestamp(6, Timestamp.valueOf(createdAt));
            preparedStatement.executeUpdate();
            var generatedKeys = preparedStatement.getGeneratedKeys();
            if (generatedKeys.next()) {
                url.setId(generatedKeys.getLong(1));
                url.setCreatedAt(createdAt);
            } else {
                throw new SQLException("DB have not returned an id after saving an entity");
            }
        }
    }

    public static Optional<List<UrlCheck>> findAll(Long url_id) throws SQLException {
        var sql = "SELECT * FROM url_checks WHERE url_id = ? ORDER BY id DESC";
        try (var conn = dataSource.getConnection();
            var stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, url_id);
            var resultSet = stmt.executeQuery();
            var result = new ArrayList<UrlCheck>();
            while (resultSet.next()) {
                var id = resultSet.getLong("id");
                var status_code = resultSet.getInt("status_code");
                var title = resultSet.getString("title");
                var h1 = resultSet.getString("h1");
                var description = resultSet.getString("description");
                var createdAt = resultSet.getTimestamp("created_at").toLocalDateTime();

                var url_check = new UrlCheck(status_code, title, h1, description);
                url_check.setId(id);
                url_check.setCreatedAt(createdAt);
                url_check.setUrlId(url_id);
                result.add(url_check);
            }
            return Optional.of(result);
        }

    }

    public static List<UrlCheck> getEntities() throws SQLException {
        var sql = "SELECT * FROM url_checks ORDER BY id DESC";
        try (var conn = dataSource.getConnection();
             var stmt = conn.prepareStatement(sql)) {
            var resultSet = stmt.executeQuery();
            var result = new ArrayList<UrlCheck>();
            while (resultSet.next()) {
                var id = resultSet.getLong("id");
                var urlId = resultSet.getLong("url_id");
                var status = resultSet.getInt("status_code");
                var title = resultSet.getString("title");
                var h1 = resultSet.getString("h1");
                var description = resultSet.getString("description");
                var createdAt = resultSet.getTimestamp("created_at").toLocalDateTime();

                var url = new UrlCheck(status, title, h1, description);
                url.setCreatedAt(createdAt);
                url.setId(id);
                url.setUrlId(urlId);
                result.add(url);
            }
            return result;
        }
    }
 }
