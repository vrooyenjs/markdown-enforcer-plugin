// The properties set the rules and limits. With failOnViolation off, a hard break only warns.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] README.md:3 goes from heading level 1 to level 3.')
assert log.contains('[WARNING] README.md:5 has a paragraph of 3 words; the soft limit is 2.')
assert !log.contains('missing.md')
assert log.contains('Checked Markdown files: 1. Soft breaks: 1. Hard breaks: 1.')
assert log.contains('BUILD SUCCESS')
