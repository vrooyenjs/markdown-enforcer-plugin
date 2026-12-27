package io.github.vrooyenjs.markdown.read;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Covers the names that GitHub gives to headings, step by step. */
class HeadingNamesTest {

    /**
     * Finds the names in a text.
     *
     * @param text the Markdown
     * @return the names
     */
    private static Set<String> names(String text) {
        return Markdown.parse(text).names();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            quoteCharacter = '"',
            textBlock =
                    """
                    Getting Started          | getting-started
                    What's new?              | whats-new
                    A & B                    | a--b
                    Two  spaces              | two--spaces
                    snake_case and a-dash    | snake_case-and-a-dash
                    Version 1.2.3            | version-123
                    x² and ½                 | x-and-
                    Éclair                   | éclair
                    日本語 です                  | 日本語-です
                    🚀 Launch                 | -launch
                    :rocket: Launch          | rocket-launch
                    `mvn verify` runs        | mvn-verify-runs
                    `a_b` and `<T>`          | a_b-and-t
                    _One_ **two** ~~three~~  | one-two-three
                    [A link](a.md) here      | a-link-here
                    [`code`](a.md)           | code
                    ![alt](a.png) Logo       | -logo
                    One<br>two               | onetwo
                    Fish &amp; chips         | fish--chips
                    1\\. Escaped             | 1-escaped
                    Closed ##                | closed
                    """)
    void aHeadingHasTheNameThatGitHubMakes(String heading, String name) {
        assertThat(names("# " + heading)).containsExactly(name);
    }

    @Test
    void theMarkAfterAnEmojiStays() {
        assertThat(names("# \u2699\uFE0F Setup")).containsExactly("\uFE0F-setup");
    }

    @Test
    void aRepeatedHeadingGetsANumber() {
        assertThat(names("# Notes\n\n## notes\n\n# Notes!\n\n# Other\n"))
                .containsExactlyInAnyOrder("notes", "notes-1", "notes-2", "other");
    }

    @Test
    void eachKindOfHeadingHasAName() {
        assertThat(names("Under\n=====\n\n> ## In a quote\n\n- ### In a list\n"))
                .containsExactlyInAnyOrder("under", "in-a-quote", "in-a-list");
    }

    @Test
    void aHeadingInACodeBlockOrFrontMatterHasNoName() {
        assertThat(names("---\n# a: b\n---\n\n```\n# Code\n```\n\n    # Code\n")).isEmpty();
    }

    @Test
    void theIdAndNameOfAnHtmlAnchorAreNames() {
        String text =
                """
                <a id="One"></a>

                Text <a name='two'></a> and <A class="x" ID = three NAME="four">more</A>.

                <p><a
                  id="five">Text</a></p>
                """;

        assertThat(names(text)).containsExactlyInAnyOrder("One", "two", "three", "four", "five");
    }

    @Test
    void otherHtmlHasNoNames() {
        String text =
                """
                <!-- <a id="comment"></a> -->

                Text <!-- <a id="comment"></a> --> and `<a id="code"></a>`.

                <abbr id="abbr"></abbr> <a href="a.md" data-id="data">link</a>

                <!-- <a id="open"></a>
                """;

        assertThat(names(text)).isEmpty();
    }

    @Test
    void anHtmlHeadingHasANameToo() {
        String text =
                """
                <div align="center">
                  <h1 align="center"><img src="a.png">My &amp; <b>project</b></h1>
                  <H2>Two</H2>
                </div>

                # Two

                <!-- <h2>Comment</h2> -->

                <hr>
                """;

        assertThat(names(text)).containsExactlyInAnyOrder("my--project", "two", "two-1");
    }

    @ParameterizedTest
    @CsvSource({
        "Foo/Foo/Foo 1, foo/foo-1/foo-1-1",
        "Foo 1/Foo/Foo/Foo, foo-1/foo/foo-2/foo-3",
        "Foo/Foo 1/Foo/Foo 1/Foo, foo/foo-1/foo-2/foo-1-1/foo-3",
        "Foo/Foo/Foo 1/Foo 1/Foo, foo/foo-1/foo-1-1/foo-1-2/foo-2",
        "Foo 2/Foo/Foo/Foo/Foo 1, foo-2/foo/foo-1/foo-3/foo-1-1"
    })
    void aRepeatedHeadingGetsTheNextFreeNumber(String headings, String names) {
        assertThat(names("# " + headings.replace("/", "\n# ")))
                .containsExactlyInAnyOrder(names.split("/"));
    }

    @Test
    void theNextHeadingEndsAnHtmlHeadingWithNoEnd() {
        assertThat(names("<h1>One<h2>Two</h2></h1>\n")).containsExactlyInAnyOrder("one", "two");
    }

    @ParameterizedTest
    @ValueSource(strings = {"<h1>x\n", "<h1 ", "<a ", "<h1><", "<!--"})
    void aLongRunOfOpenTagsIsReadFast(String tag) {
        String text = "<div>\n" + tag.repeat(40_000) + "\n";
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> names(text));
    }
}
