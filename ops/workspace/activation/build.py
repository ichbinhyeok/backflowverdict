"""Build a workspace release with acquisition tracking atop the pinned app JAR."""

import argparse
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZipFile, ZIP_DEFLATED

CLASSES = "BOOT-INF/classes/"
LIBRARIES = "BOOT-INF/lib/"


def build(source, output):
    if source.resolve() == output.resolve():
        raise ValueError("The output must differ from the pinned app JAR.")

    with tempfile.TemporaryDirectory(prefix="backflow-acquisition-") as temp, ZipFile(source) as base:
        root = Path(temp)
        classes = root / CLASSES
        libraries = root / LIBRARIES
        compiled = root / "compiled"
        for member in base.namelist():
            if not member.endswith("/") and member.startswith((CLASSES, LIBRARIES)):
                base.extract(member, root)
        compiled.mkdir()

        subprocess.run(
            ["javac", "--release", "21", "-parameters",
             "-cp", os.pathsep.join((str(classes), str(libraries / "*"))),
             "-d", str(compiled), *(str(file) for file in sorted(Path(__file__).parent.glob("*.java")))],
            check=True,
        )
        original = set(base.namelist())
        additions = sorted(compiled.rglob("*.class"))
        if not additions or any(CLASSES + file.relative_to(compiled).as_posix() in original for file in additions):
            raise ValueError("Acquisition classes must only add entries to the pinned app JAR.")

        with ZipFile(output, "w") as release:
            for entry in base.infolist():
                release.writestr(entry, base.read(entry))
            for file in additions:
                release.write(file, CLASSES + file.relative_to(compiled).as_posix(), compress_type=ZIP_DEFLATED)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    build(args.source, args.output)
