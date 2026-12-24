import os
import subprocess
import tempfile
import unittest
from pathlib import Path


class HttpsCheck(unittest.TestCase):
    def test_fresh_and_renamed_owner(self):
        script = Path(__file__).resolve().parents[1] / "check-https.sh"
        with tempfile.TemporaryDirectory() as directory:
            curl = Path(directory) / "curl"
            curl.write_text('''#!/usr/bin/env bash
case "${!#}" in
    */wicket/) echo https://mini.example.ts.net/wicket/login ;;
    */graphql)
        while [[ $1 != -o ]]; do shift; done
        echo '{"data":{"simple":{"timesheet_WeeklyEditor":{"typedWeek":{"owner":{"name":"'"$NAME"'","id":"123"},"days":[1,2,3,4,5,6,7]}}}}}' > "$2"
        echo 200 ;;
    *) echo 'href="/timesheet/index.html"' ;;
esac
''')
            curl.chmod(0o700)
            for name, expected, success in [("Dan", "", True), ("Daniel", "123", True), ("Dan", "456", False)]:
                with self.subTest(name=name, expected=expected):
                    result = subprocess.run([script, "https://mini.example.ts.net"], capture_output=True,
                                            env=dict(os.environ, PATH=directory + ":" + os.environ["PATH"],
                                                     NAME=name, EXPECTED_OWNER_ID=expected))
                    self.assertEqual(result.returncode == 0, success, result.stderr)
