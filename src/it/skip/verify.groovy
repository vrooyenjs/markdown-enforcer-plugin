// The skip property turns the check off, so a broken link does not fail the build.
def log = new File(basedir, 'build.log').text
assert log.contains('Markdown check skipped.')
assert !log.contains('Checked Markdown files:')
assert log.contains('BUILD SUCCESS')
