
import ast
import json
import urllib.request
from pathlib import Path

url = "https://raw.githubusercontent.com/swar/nba_api/master/src/nba_api/stats/library/data.py"

with urllib.request.urlopen(url, timeout=30) as response:
    source = response.read().decode("utf-8")


tree = ast.parse(source)

players = None

for node in tree.body:
    if isinstance(node, ast.Assign):
        if any(
            isinstance(target, ast.Name) and target.id == "players"
            for target in node.targets
        ):
            players = ast.literal_eval(node.value)
            break

if players is None:
    raise ValueError("Cannot find NBA players data")

result = [
    {
        "nbaPlayerId": player[0],
        "firstName": player[2],
        "lastName": player[1],
        "fullName": player[3],
        "isActive": player[4]
    }
    for player in players
]

output = (
    Path(__file__).resolve().parent
    / "src/main/resources/data/nba-players.json"
)

output.parent.mkdir(parents=True, exist_ok=True)

with output.open("w", encoding="utf-8") as file:
    json.dump(result, file, ensure_ascii=False, indent=2)

print(f"Successfully exported {len(result)} NBA players")
print(f"Saved to: {output}")
