#!/usr/bin/env python3
"""Validate shared/blocked-signatures/app-signatures.json.

Checks JSON syntax, the JSON Schema in shared/config-schema/, and that no
package is listed twice for the same platform. Exits non-zero on any error.
"""
import json
import sys
from pathlib import Path

import jsonschema

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / "shared/blocked-signatures/app-signatures.json"
SCHEMA = ROOT / "shared/config-schema/app-signatures.schema.json"


def main() -> int:
    try:
        data = json.loads(DATA.read_text(encoding="utf-8"))
    except json.JSONDecodeError as e:
        print(f"::error file={DATA.relative_to(ROOT)},line={e.lineno}::Invalid JSON: {e.msg}")
        return 1

    schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
    validator = jsonschema.Draft7Validator(schema)
    errors = sorted(validator.iter_errors(data), key=lambda e: list(e.path))
    for err in errors:
        where = "/".join(str(p) for p in err.path) or "(root)"
        print(f"::error file={DATA.relative_to(ROOT)}::{where}: {err.message}")

    seen = set()
    for i, sig in enumerate(data.get("signatures", [])):
        key = (sig.get("packageName"), sig.get("platform"))
        if key in seen:
            print(f"::error file={DATA.relative_to(ROOT)}::signatures/{i}: duplicate {key[0]} for {key[1]}")
            errors.append(key)
        seen.add(key)

    if errors:
        return 1
    print(f"OK: {len(data['signatures'])} signatures valid")
    return 0


if __name__ == "__main__":
    sys.exit(main())
