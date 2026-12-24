import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

from check_migrations import PREFIX, verify


class ReleaseTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        self.first = "V20261224_0657__create_timesheet_schema.sql"
        self.previous = self.jar("old", self.first)

    def jar(self, name, *scripts, sql="SELECT 1", engines=("h2", "postgresql")):
        path = self.root / name
        with ZipFile(path, "w") as jar:
            for script in scripts:
                for engine in engines:
                    jar.writestr(PREFIX + engine + "/" + script, sql)
        return path

    def test_same_or_later(self):
        verify(self.previous, self.previous)
        verify(self.jar("next", self.first, "V20261224_0658__index.sql"), self.previous)

    def test_refuse_invalid_or_rewritten_history(self):
        for script in ("V20261224_0657__duplicate.sql", "V20261224_0656__older.sql",
                       "V20260229_1015__date.sql", "V20261224_2400__time.sql",
                       "V20261224_1260__minute.sql", "V20261224_0700__.sql", "V2__other.sql"):
            with self.subTest(script=script), self.assertRaises(ValueError):
                verify(self.jar("next", self.first, script), self.previous)
        with self.assertRaises(ValueError):
            verify(self.jar("changed", self.first, sql="SELECT 2"), self.previous)
        with self.assertRaises(ValueError):
            verify(self.jar("removed", "V20261224_0658__index.sql"), self.previous)
        with self.assertRaises(ValueError):
            verify(self.previous, self.jar("legacy"))

    def test_independent_histories(self):
        for engine in ("postgresql", "h2"):
            with self.assertRaises(ValueError):
                verify(self.jar("incomplete", self.first, engines=[engine]))
        candidate = self.jar("next", self.first)
        with ZipFile(candidate, "a") as jar:
            jar.writestr(PREFIX + "postgresql/V20270101_1200__index.sql", "SELECT 2")
        verify(candidate, self.previous)
        with self.assertRaises(ValueError):
            verify(self.previous, candidate)
