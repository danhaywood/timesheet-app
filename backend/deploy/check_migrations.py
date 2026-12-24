"""Check the migration files actually packaged for deployment, including reused JARs."""

import datetime
import re
import sys
import zipfile

PREFIX = "BOOT-INF/classes/db/migration/"


def migrations(jar):
    scripts = {}
    with zipfile.ZipFile(jar) as archive:
        for item in archive.infolist():
            if item.is_dir() or not item.filename.startswith(PREFIX):
                continue
            name = item.filename[len(PREFIX):]
            match = re.fullmatch(r"V([0-9]{8}_[0-9]{4})__[a-zA-Z0-9][a-zA-Z0-9_]*\.sql", name)
            if not match:
                raise ValueError(f"Invalid migration name: {name}")
            version = match[1]
            try:
                datetime.datetime.strptime(version, "%Y%m%d_%H%M")
            except ValueError as error:
                raise ValueError(f"Invalid migration timestamp: {name}") from error
            if version in scripts:
                raise ValueError(f"Duplicate migration timestamp: {name}")
            scripts[version] = (name, archive.read(item))
    if not scripts:
        raise ValueError(f"No Flyway migrations in {jar}. See the first switch in runbook step 11.")
    return scripts


def verify(candidate, previous=None):
    new = migrations(candidate)
    if previous:
        old = migrations(previous)
        for version, (name, sql) in old.items():
            if new.get(version) != (name, sql):
                raise ValueError(f"Missing or modified released migration: {name}")
        for version in new.keys() - old.keys():
            if version <= max(old):
                raise ValueError(f"Migration {version} must follow {max(old)}")
    return sorted(new)


if __name__ == "__main__":
    try:
        versions = verify(*sys.argv[1:])
        print("Verified Flyway migrations through", versions[-1])
    except (ValueError, OSError, zipfile.BadZipFile) as error:
        sys.exit(str(error))
