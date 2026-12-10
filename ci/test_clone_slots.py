"""Exercise production clone policy with a host JDK, independently of Android SDK."""
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]


class CloneSlotsTests(unittest.TestCase):
    def test_configurable_clone_policy(self):
        with tempfile.TemporaryDirectory(prefix='miapp-policy-') as output:
            subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-d', output,
                            str(ROOT/'src/main/java/io/github/isxlan0/miappxspace/CloneSlots.java'),
                            str(ROOT/'ci/CloneSlotsTest.java')], check=True)
            subprocess.run(['java', '-cp', output,
                            'io.github.isxlan0.miappxspace.CloneSlotsTest'], check=True)
