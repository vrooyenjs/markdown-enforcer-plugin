package io.github.vrooyenjs.markdown.rule;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Covers which file or folder a link points to. */
class LinkTargetTest {

    /** The file that has the links. */
    private static final String FROM = "docs/guide.md";

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            textBlock =
                    """
                    setup.md               | setup.md       | docs/setup.md     | ''
                    ./setup.md             | ./setup.md     | docs/setup.md     | ''
                    ../README.md           | ../README.md   | README.md         | ''
                    ..                     | ..             | ''                | ''
                    /README.md             | /README.md     | README.md         | ''
                    /                      | /              | ''                | ''
                    api/                   | api/           | docs/api          | ''
                    api//a.md              | api//a.md      | docs/api/a.md     | ''
                    setup.md#install       | setup.md       | docs/setup.md     | install
                    logo.png?raw=true      | logo.png       | docs/logo.png     | ''
                    logo.png?a=b#c?d       | logo.png       | docs/logo.png     | c?d
                    my%20file.md           | my%20file.md   | docs/my file.md   | ''
                    caf%C3%A9.md           | caf%C3%A9.md   | docs/café.md     | ''
                    a%23b.md               | a%23b.md       | docs/a#b.md       | ''
                    a%24b%5C.md            | a%24b%5C.md    | docs/a$b\\.md     | ''
                    100%.md                | 100%.md        | docs/100%.md      | ''
                    a.md#caf%C3%A9         | a.md           | docs/a.md         | café
                    a.md#                  | a.md           | docs/a.md         | ''
                    a+b.md                 | a+b.md         | docs/a+b.md       | ''
                    a/b:c.md               | a/b:c.md       | docs/a/b:c.md     | ''
                    """)
    void aLinkPointsToAPath(String destination, String written, String path, String heading) {
        assertThat(LinkTarget.of(FROM, destination))
                .contains(new LinkTarget(written, path, heading));
    }

    @ParameterizedTest
    @CsvSource({
        "'', ''",
        "#install, install",
        "?plain=1, ''",
        "#, ''",
        "?plain=1#L10, ''",
        "?a=b&plain=1&c=d#L10, ''",
        "?plain=10#a, a",
        "#?plain=1, ?plain=1"
    })
    void aLinkWithNoPathPointsToItsOwnFile(String destination, String heading) {
        assertThat(LinkTarget.of(FROM, destination)).contains(new LinkTarget("", FROM, heading));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://example.org/a.md",
                "HTTP://example.org",
                "mailto:a@example.org",
                "//example.org/a.md"
            })
    void aWebLinkHasNoTarget(String destination) {
        assertThat(LinkTarget.of(FROM, destination)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"../../issues", "../../docs/guide.md", "/../a.md", "%2E%2E/../a.md"})
    void aLinkThatLeavesTheRootHasNoTarget(String destination) {
        assertThat(LinkTarget.of(FROM, destination)).isEmpty();
    }

    @Test
    void aLinkInTheRootStartsThere() {
        assertThat(LinkTarget.of("README.md", "a.md")).contains(new LinkTarget("a.md", "a.md", ""));
    }
}
