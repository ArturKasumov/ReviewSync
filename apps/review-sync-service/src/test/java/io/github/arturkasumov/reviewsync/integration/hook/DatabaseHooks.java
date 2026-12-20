package io.github.arturkasumov.reviewsync.integration.hook;

import io.cucumber.java.Before;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;

@RequiredArgsConstructor
public class DatabaseHooks {

    private final JdbcTemplate jdbcTemplate;

    @Before
    public void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE merge_request_comment, merge_request");
    }
}
