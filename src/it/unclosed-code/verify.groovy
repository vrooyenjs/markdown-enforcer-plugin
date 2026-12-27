// A code block that is never closed fails the build.
def log = new File(basedir, 'build.log').text
assert log.contains('[ERROR] README.md:3 opens a code block that is never closed.')
assert log.contains('Checked Markdown files: 1. Soft breaks: 0. Hard breaks: 1.')
assert log.contains('BUILD FAILURE')
