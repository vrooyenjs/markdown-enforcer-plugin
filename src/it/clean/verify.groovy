// A clean project passes, with no warning. Only the Markdown files count.
def log = new File(basedir, 'build.log').text
assert log.contains('Checked Markdown files: 2. Soft breaks: 0. Hard breaks: 0.')
assert !log.contains('[WARNING]')
assert log.contains('BUILD SUCCESS')
