// The root checks the files of its module, and the module does not check them again.
def log = new File(basedir, 'build.log').text
assert log.contains('[WARNING] child/README.md:3 goes from heading level 1 to level 3.')
assert log.contains('Checked Markdown files: 2. Soft breaks: 1. Hard breaks: 0.')
assert log.count('Checked Markdown files:') == 1
assert log.contains('BUILD SUCCESS')
