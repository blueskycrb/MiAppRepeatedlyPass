"""Run production native title wrappers on Linux without a phone or ROM libraries."""
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
CXX = shutil.which('g++')


@unittest.skipUnless(sys.platform.startswith('linux') and CXX, 'Linux host C++ compiler required')
class NativeTitlesTests(unittest.TestCase):
    def test_decimal_suffixes_and_ownership(self):
        with tempfile.TemporaryDirectory(prefix='miapp-titles-') as output:
            binary = Path(output)/'titles'
            subprocess.run([CXX, '-std=c++17', '-Wall', '-Wextra', '-fsanitize=address,undefined',
                            '-fno-omit-frame-pointer', '-g', '-pthread', '-I'+str(ROOT/'ci/host-stubs'),
                            str(ROOT/'ci/native_titles_test.cpp'), '-o', str(binary)], check=True)
            subprocess.run([str(binary), str(Path(output)/'owner-labels.tsv')], check=True)
