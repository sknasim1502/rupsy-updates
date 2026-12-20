import json
import os

code = int(os.environ["CODE"])
name = os.environ["NAME"]
repo = os.environ["GITHUB_REPOSITORY"]
notes = open("AutoReply/RELEASE_NOTES.txt", encoding="utf-8").read()
info = {
    "code": code,
    "name": "Rupsy Version " + name,
    "notes": notes,
    "url": "https://github.com/%s/releases/download/v%d/Rupsy-%s.apk" % (repo, code, name),
}
with open("update.json", "w", encoding="utf-8") as f:
    json.dump(info, f, ensure_ascii=False, indent=2)
