# markdown-enforcer-maven-plugin

[![Build](https://github.com/vrooyenjs/markdown-enforcer-plugin/actions/workflows/build.yml/badge.svg)](https://github.com/vrooyenjs/markdown-enforcer-plugin/actions/workflows/build.yml)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.vrooyenjs/markdown-enforcer-maven-plugin)](https://central.sonatype.com/artifact/io.github.vrooyenjs/markdown-enforcer-maven-plugin)

A Maven plugin that keeps Markdown files correct and easy to read. Its `check` goal runs in
`validate`, and reads each Markdown file of a project. A broken link fails the build before any test
starts.

## The rules

| Rule | Default | What breaks it |
|------|---------|----------------|
| `missingFile` | `fail` | A link or image points to a file or folder that does not exist. |
| `missingHeading` | `fail` | A link points to a heading that does not exist. |
| `unclosedCode` | `fail` | A fenced code block is never closed. |
| `tableCells` | `warn` | A table row has more or fewer cells than its header. |
| `headingLevel` | `warn` | A heading skips a level, such as `##` and then `####`. |
| `sectionHeading` | `warn` | Text or a table comes before the first heading. |
| `textSize` | `fail` | A paragraph, list, table or section is over its [limit](#limits-on-size). Over a soft limit only warns. |

Each rule is `fail`, `warn` or `off`. The goal lists every break before it fails the build:

```
[ERROR] docs/guide.md:12 links to setup.md, which does not exist.
[ERROR] docs/guide.md:30 links to setup.md#install, but setup.md has no such heading.
[ERROR] docs/api.md:8 opens a code block that is never closed.
[WARNING] docs/api.md:41 has 4 cells; the table header has 3.
[WARNING] docs/api.md:60 goes from heading level 2 to level 4.
[WARNING] docs/api.md:72 has a paragraph of 108 words; the soft limit is 100.
```

It never opens a web link. So a build does not fail when a website or the network is down.

A link is right only if it works in a fresh clone, on each system:

- A link to a file that git ignores counts as missing. So does a link to an empty folder.
  Only the `.gitignore` in the root counts, not one in a folder below it.
- A link in the wrong case counts as missing: `Guide.md` for `guide.md`.
- A link that starts with `/` starts at the root. One that leaves the root is not checked.
- Links and images written in HTML, such as `<a href>` and `<img src>`, are not checked.
- Links in code, in HTML comments and in front matter are not checked. A footnote such as `[^1]`
  is not a link, but the links in its text are checked.
- A heading has the name that GitHub gives it: `#whats-new` for `What's new?`. The second one with
  the same name is `#whats-new-1`, or the next free number. An HTML heading has a
  name too, and so has an `<a>` with an `id` or a `name`.
- A heading is checked only in a Markdown file. So `Order.java#L10` needs only the file.
- `#top` is always right. So is a line in the source of a file, such as `guide.md?plain=1#L10`.

## Limits on size

These keep a file from turning into a wall of text. Each part has two limits:

- **Soft:** the setting. A part over it logs a warning.
- **Hard:** `variance` percent above the soft limit, rounded up. A part over it fails the build.

A part exactly at a limit keeps to it. A limit of `0` is no limit.

| Setting | Soft limit | Hard limit, at a variance of 10% | What it counts |
|---------|-----------:|---------------------------------:|----------------|
| `paragraphWords` | 100 | 110 | Words in a paragraph. |
| `itemWords` | 60 | 66 | Words in a list item, without the lists in it. |
| `listItems` | 20 | 22 | Items in a list, without the lists in it. |
| `tableRows` | 30 | 33 | Rows in a table, without its header. |
| `tableColumns` | 7 | 8 | Columns in a table. |
| `cellWords` | 30 | 33 | Words in a table cell. |
| `sectionWords` | 400 | 440 | Words from one heading to the next, in paragraphs and lists. |

So a long text needs headings. A word has a letter or a digit. Images, HTML and code blocks have no
words.

## Use

The plugin is on
[Maven Central](https://central.sonatype.com/artifact/io.github.vrooyenjs/markdown-enforcer-maven-plugin).
It needs Java 21 and Maven 3.2.3, or newer. Add it to the `plugins` of your POM:

```xml
<plugin>
  <groupId>io.github.vrooyenjs</groupId>
  <artifactId>markdown-enforcer-maven-plugin</artifactId>
  <version>1.0.0</version>
  <!-- In a project with modules, the root checks the files of each module too. -->
  <inherited>false</inherited>
  <executions>
    <execution>
      <goals>
        <goal>check</goal>
      </goals>
    </execution>
  </executions>
</plugin>
```

## Settings

Each setting is optional.

| Setting | Default | What it does |
|---------|---------|--------------|
| `missingFile`, `missingHeading`, `unclosedCode`, `tableCells`, `headingLevel`, `sectionHeading`, `textSize` | see above | `fail`, `warn` or `off`. |
| `paragraphWords` and the other limits | see above | The soft limit on the size of a part. |
| `variance` | `10` | How many percent each hard limit is above its soft limit. `0` makes the two the same. |
| `excludes` | none | More files to skip, as lines of a `.gitignore`. |
| `failOnViolation` | `true` | `false` logs a hard break as a warning. |
| `skip` | `false` | `true` skips the check. |
| `root` | `${project.basedir}` | The folder to check. |

Each setting but `excludes` and `root` has a property, such as
`-Dmarkdown-enforcer.tableCells=off`. A value in the POM wins over a property.

```xml
<configuration>
  <headingLevel>fail</headingLevel>
  <tableCells>off</tableCells>
  <paragraphWords>80</paragraphWords>
  <variance>25</variance>
  <excludes>
    <exclude>docs/api/</exclude>
    <exclude>CHANGELOG.md</exclude>
  </excludes>
</configuration>
```

To add the plugin to a project with long texts, start with `<textSize>warn</textSize>`. The build then
passes while you shorten them.

## Which files it checks

Each `.md` and `.markdown` file that the root `.gitignore` does not ignore. It does not
follow links of the file system.

## Build from source

The build needs Java 21 or newer. The Maven Wrapper (`mvnw`, or `mvnw.cmd` on Windows) downloads
Maven.

```
./mvnw verify
```

This runs the unit tests, the sample projects in `src/it` and every quality gate. Two gates need more
than Maven:

- The OWASP dependency check needs two free keys in environment variables: `NVD_API_KEY`, from
  https://nvd.nist.gov/developers/request-an-api-key, and `OSS_INDEX_TOKEN`, a personal access token
  from https://guide.sonatype.com/register. To build without the check, pass
  `-Ddependency-check.skip`.
- The scan for secrets downloads gitleaks from GitHub. To build without it, pass `-Dgitleaks.skip`.

## Security

To report a vulnerability, see the [security policy](SECURITY.md).
