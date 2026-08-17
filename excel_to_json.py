import json
from pathlib import Path
import pandas as pd

def parse_blockphysics_excel(excel_path: Path, output_json_path: Path):
    if not excel_path.exists():
        print(f"Error: Could not find input file at {excel_path}")
        return

    # Read the Excel sheet
    df = pd.read_excel(excel_path, sheet_name='BlockPhysics')

    data = {}

    for _, row in df.iterrows():
        category_name = str(row.get("name", "")).strip()
        if not category_name or pd.isna(row.get("name")):
            continue

        # Helper: parse newline-separated string into a list of strings
        def parse_list(val):
            if pd.isna(val) or not str(val).strip():
                return []
            return [item.strip() for item in str(val).split("\n") if item.strip()]

        # Helper: parse boolean values correctly from pandas/excel types
        def parse_bool(val):
            if pd.isna(val):
                return False
            if isinstance(val, bool):
                return val
            return str(val).strip().lower() in ("true", "1", "t", "yes")

        # Helper: parse numerical values safely
        def parse_number(val, default=0.0, is_int=False):
            if pd.isna(val) or str(val).strip() == "":
                return 0 if is_int else default
            try:
                return int(float(val)) if is_int else float(val)
            except (ValueError, TypeError):
                return 0 if is_int else default

        # Construct base category dictionary
        category_data = {
            "mass": parse_number(row.get("mass"), 0.0),
            "strength": parse_number(row.get("strength"), 0.0),
            "bounce": parse_number(row.get("bounce"), 0.0),
            "slideChance": parse_number(row.get("slideChance"), 0.0),
            "radial": parse_number(row.get("radial"), 0, is_int=True),
            "linear": parse_number(row.get("linear"), 0, is_int=True),
            "arc": parse_number(row.get("arc"), 0, is_int=True),
            "falling": parse_bool(row.get("falling")),
            "ceiling": parse_bool(row.get("ceiling")),
            "fragile": parse_bool(row.get("fragile")),
            "slide": parse_bool(row.get("slide")),
            "hanging": parse_bool(row.get("hanging")),
            "attach": parse_bool(row.get("attach")),
            "attachIgnore": parse_list(row.get("attachIgnore"))
        }

        # Parse nested 'natural' JSON string if present
        natural_raw = row.get("natural")
        if not pd.isna(natural_raw) and str(natural_raw).strip():
            try:
                category_data["natural"] = json.loads(str(natural_raw).strip())
            except json.JSONDecodeError:
                print(f"Warning: Invalid JSON in 'natural' field for '{category_name}'. Skipping field.")

        # Append blocks list
        category_data["blocks"] = parse_list(row.get("blocks"))

        data[category_name] = category_data

    # Ensure target parent directories exist
    output_json_path.parent.mkdir(parents=True, exist_ok=True)

    # Write formatted JSON output
    with open(output_json_path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=4)

    print(f"Successfully converted '{excel_path.name}' to '{output_json_path.name}'!")

if __name__ == "__main__":
    # Get directory where script is located
    PROJECT_ROOT = Path(__file__).parent.resolve()

    EXCEL_FILE = PROJECT_ROOT / "blockphysics_Gemini_Updated.xlsx"
    JSON_FILE = PROJECT_ROOT / "src" / "main" / "resources" / "bpo_remake" / "special" / "blockphysics.json"

    parse_blockphysics_excel(EXCEL_FILE, JSON_FILE)