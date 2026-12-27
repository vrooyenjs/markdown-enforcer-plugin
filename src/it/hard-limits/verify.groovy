// The hard limit is 10% above the soft one by default. Over it, the build fails.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] README.md:3 has a paragraph of 11 words; the soft limit is 10.')
assert log.contains('[ERROR] README.md:5 has a paragraph of 14 words; the hard limit is 11.')
assert log.contains('Checked Markdown files: 1. Soft breaks: 1. Hard breaks: 1.')
assert log.contains('BUILD FAILURE')
