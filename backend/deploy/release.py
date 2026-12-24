"""Build and inspect a release without running code from the candidate image."""
import subprocess
import tempfile
import zipfile
from pathlib import Path

from check_migrations import verify

HERE = Path(__file__).resolve().parent


def output(*args):
    return subprocess.check_output(args, text=True).strip()


def run(*args, **kwargs):
    subprocess.run(args, check=True, **kwargs)


def inspect(kind, ref, field):
    return output("docker", kind, "inspect", "-f", "{{" + field + "}}", ref)


def image_id(ref):
    return inspect("image", ref, ".Id")


def extract(image, path):
    container = output("docker", "create", image)
    try:
        run("docker", "cp", container + ":/app/timesheet.jar", path)
    finally:
        run("docker", "rm", container, stdout=subprocess.DEVNULL)


def verify_image(image, revision, previous=None):
    if inspect("image", image, 'index .Config.Labels "org.opencontainers.image.revision"') != revision:
        raise ValueError("Unexpected image revision")
    with tempfile.TemporaryDirectory() as folder:
        jar = Path(folder) / "candidate.jar"
        extract(image, jar)
        with zipfile.ZipFile(jar) as archive:
            if archive.testzip() or not archive.read("BOOT-INF/classes/static/timesheet/index.html"):
                raise ValueError("Invalid executable or missing editor")
        old = Path(folder) / "previous.jar"
        if previous:
            extract(previous, old)
        print("Verified migrations", verify(jar, old if previous else None))


def build(revision, skip):
    tag = "timesheet-backend:" + revision
    run("docker", "build", "--file", HERE / "Dockerfile", "--tag", tag,
        "--build-arg", "REVISION=" + revision, "--build-arg", "SKIP_TESTS=" + str(skip).lower(), ".")
    image = image_id(tag)
    verify_image(image, revision)
    print("Staged", revision, image)


if __name__ == "__main__":
    import sys
    build(sys.argv[1], len(sys.argv) == 3 and sys.argv[2] == "--skip-tests")
