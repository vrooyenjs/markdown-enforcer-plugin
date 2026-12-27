// The POM sets what each rule does, and skips a folder.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] README.md:3 links to missing.md, which does not exist.')
assert !log.contains('#missing')
assert log.contains('[ERROR] README.md:7 has 1 cell; the table header has 2.')
assert log.contains('[WARNING] README.md:9 has a list item of 7 words; the hard limit is 2.')
assert log.contains('Checked Markdown files: 1. Soft breaks: 2. Hard breaks: 1.')
assert log.contains('BUILD FAILURE')
