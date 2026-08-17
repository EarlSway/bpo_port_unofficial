import json
from pathlib import Path
import pandas as pd
import openpyxl

def parse_blockphysics_json(json_path: Path, output_excel_path: Path):
    if not json_path.exists():
        print(f"Error: Could not find input file at {json_path}")
        return

    with open(json_path, 'r', encoding='utf-8') as f:
        data = json.load(f)

    rows = []
    
    for category_name, category_data in data.items():
        # 1. Format lists (blocks and attachIgnore) as newline-separated strings for clean Excel viewing
        blocks = category_data.get("blocks", [])
        blocks_str = "\n".join(blocks) if isinstance(blocks, list) else str(blocks)

        attach_ignore = category_data.get("attachIgnore", [])
        attach_ignore_str = "\n".join(attach_ignore) if isinstance(attach_ignore, list) else str(attach_ignore)

        # 2. Format 'natural' nested object as a compact JSON string if present, else empty string
        natural_data = category_data.get("natural")
        natural_str = json.dumps(natural_data) if natural_data is not None else ""

        # 3. Construct the row matching your exact requested columns
        row = {
            "name": category_name,
            "mass": category_data.get("mass", ""),
            "strength": category_data.get("strength", ""),
            "bounce": category_data.get("bounce", ""),
            "slideChance": category_data.get("slideChance", ""),
            "radial": category_data.get("radial", ""),
            "linear": category_data.get("linear", ""),
            "arc": category_data.get("arc", ""),
            "falling": category_data.get("falling", ""),
            "ceiling": category_data.get("ceiling", ""),
            "fragile": category_data.get("fragile", ""),
            "slide": category_data.get("slide", ""),
            "hanging": category_data.get("hanging", ""),
            "attach": category_data.get("attach", ""),
            "attachIgnore": attach_ignore_str,
            "natural": natural_str,
            "blocks": blocks_str
        }
        rows.append(row)

    # Convert to DataFrame
    df = pd.DataFrame(rows)

    # Export to Excel with text wrapping enabled for multi-line block lists
    with pd.ExcelWriter(output_excel_path, engine='openpyxl') as writer:
        df.to_excel(writer, index=False, sheet_name='BlockPhysics')
        
        # Format cells with text wrapping and top vertical alignment
        worksheet = writer.sheets['BlockPhysics']
        for row in worksheet.iter_rows(min_row=2, max_col=len(df.columns), max_row=len(df) + 1):
            for cell in row:
                cell.alignment = openpyxl.styles.Alignment(wrap_text=True, vertical='top')

    print(f"Successfully converted '{json_path.name}' to '{output_excel_path.name}'!")

if __name__ == "__main__":
    # Get the directory where THIS script is located
    PROJECT_ROOT = Path(__file__).parent.resolve()
    
    # Relative path navigation from script directory
    JSON_FILE = PROJECT_ROOT / "src" / "main" / "resources" / "bpo_remake" / "special" / "blockphysics.json"
    EXCEL_FILE = PROJECT_ROOT / "blockphysics.xlsx"
    
    parse_blockphysics_json(JSON_FILE, EXCEL_FILE)