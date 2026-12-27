// Each wrong link is listed with its line, and no right one. Then the build fails.
def log = new File(basedir, 'build.log').text
def missing = [
    '3 links to missing.md', '3 links to missing/', '4 links to /guide.md', '5 links to missing.md',
    '6 links to reference.md', '7 links to missing.png', '8 links to your%20file.md',
    '9 links to Guide.md', '10 links to ../ignored.md', '14 links to cell.md']
missing.each { assert log.contains("[ERROR] docs/guide.md:${it}, which does not exist.") }
assert !log.contains('README.md:')
assert log.contains('Checked Markdown files: 3. Soft breaks: 0. Hard breaks: 10.')
assert log.contains('Hard breaks in Markdown files: 10. Each is listed above.')
assert log.contains('BUILD FAILURE')
