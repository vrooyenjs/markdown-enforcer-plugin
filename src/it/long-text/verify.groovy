// Each part over its soft limit in the POM, but not over its hard limit, warns, so the build passes.
def log = new File(basedir, 'build.log').text
def breaks = [
    '1 has text with no heading above it.', '3 has a section of 15 words; the soft limit is 10.',
    '5 has a paragraph of 6 words; the soft limit is 5.', '7 has a list of 3 items; the soft limit is 2.',
    '8 has a list item of 5 words; the soft limit is 4.', '13 has a table of 2 rows; the soft limit is 1.',
    '13 has a table of 3 columns; the soft limit is 2.', '15 has a table cell of 4 words; the soft limit is 3.']
breaks.each { assert log.contains("[WARNING] README.md:${it}") }
assert log.contains('Checked Markdown files: 1. Soft breaks: 8. Hard breaks: 0.')
assert log.contains('BUILD SUCCESS')
