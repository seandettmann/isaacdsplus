"""Optional Linux integration check. Pass a built host engine and your own Eternal game file."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile


def check(engine, game, character, left, blocked=False):
    daily = character is None
    mods = "thegone,bumba,continuum,basementory,flashseed,staton,basetime,pilllog,itemnomicon"
    if daily:
        mods += ",challengelab"
    script = ["30 down 32", "33 up 32", "70 down 32", "73 up 32", "140 click 465 560"]
    for i in range(left):
        script.extend([f"{220+i*27} down 37", f"{222+i*27} up 37"])
    script.extend(["305 eval seed daily" if daily else "305 click 765 579",
                   "490 eval basementory json", "499 eval seed record",
                   "500 eval continuum save", "520 eval basementory state",
                   "590 click 465 560", "789 eval seed record", "790 eval basementory json"])
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        shutil.copy2(engine, root / "engine")
        saves = root / "saves"
        saves.mkdir()
        (saves / "thegone_eternal.txt").write_text("the_gone = 1\n")
        (saves / "bumba_eternal.txt").write_text("bumba = 1\n")
        if blocked:
            (saves / "continuum_eternal.txt").mkdir()
        (root / "input").write_text("\n".join(script) + "\n")
        env = {k: v for k, v in os.environ.items() if not k.startswith("ISAAC_")}
        env.update(HOME=tmp, XDG_DATA_HOME=tmp, SDL_AUDIODRIVER="dummy",
                   SDL_VIDEODRIVER="offscreen", ISAAC_DAILY_DATE="20261225",
                   ISAAC_MENUUI="1", ISAAC_MODS=mods)
        run = subprocess.run(["./engine", str(game), "--headless", "--norender",
                              "--script", "input", "--frames", "820"], cwd=root, env=env,
                             stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                             text=True, timeout=90, check=True)
        lines = run.stdout.splitlines()
        before, after = [json.loads(line.split(" ", 1)[1]) for line in lines
                         if line.startswith("[basementory] {")]
        assert before["game"] == "eternal" and before["seed"]
        for key in ("char", "start", "seed", "items", "chaps"):
            assert before[key] == after[key], key
        assert after["time"] > before["time"]
        if daily:
            assert "daily" in after["flags"] and "practice" not in after["flags"]
            assert sum("active 20261225" in line for line in lines if line.startswith("[daily]")) == 2
        else:
            assert before["char"] == character
        if blocked:
            assert "continuum: can't write" in run.stdout and "[basementory] running 1" in run.stdout
            assert "continued" not in after["flags"]
        else:
            assert "continuum: run resumed" in run.stdout and "continued" in after["flags"]
    print("PASS", character or "Daily", "blocked write" if blocked else "resume")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("engine", type=Path)
    parser.add_argument("game", type=Path)
    args = parser.parse_args()
    for case in [("Bumba", 1), ("The Gone", 2), (None, 0), ("Bumba", 1, True)]:
        check(args.engine.resolve(), args.game.resolve(), *case)
