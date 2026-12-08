package hexlet.code.dto;

import java.util.List;
import java.util.Map;

import hexlet.code.model.UrlCheck;
import lombok.Getter;
import hexlet.code.model.Url;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@RequiredArgsConstructor
@Getter
public class UrlsPage extends BasePage {
    private final List<Url> urls;
    @Setter
    private Map<Long, UrlCheck> checks;
}
