// A table row and a heading level only warn, so the build passes.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] README.md:3 goes from heading level 2 to level 4.')
assert log.contains('[WARNING] README.md:10 has 1 cell; the table header has 2.')
assert log.contains('[WARNING] README.md:11 has 3 cells; the table header has 2.')
assert log.contains('Checked Markdown files: 1. Soft breaks: 3. Hard breaks: 0.')
assert log.contains('BUILD SUCCESS')
