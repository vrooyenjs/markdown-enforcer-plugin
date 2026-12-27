// Each link to a missing heading is listed with its line, and no right one. Then the build fails.
def log = new File(basedir, 'build.log').text
def missing = [
    '3 links to #none, but this file',
    '4 links to ../README.md#none, but ../README.md',
    '5 links to #Wrong-links, but this file',
    '6 links to ../README.md#notes-3, but ../README.md',
    '7 links to #code, but this file']
missing.each { assert log.contains("[ERROR] docs/guide.md:${it} has no such heading.") }
assert !log.contains('[ERROR] README.md:')
assert log.contains('Checked Markdown files: 2. Soft breaks: 0. Hard breaks: 5.')
assert log.contains('BUILD FAILURE')
