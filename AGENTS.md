# Isaac DS+

Develop on `seandettmann/isaacdsplus:develop`. Read PROJECT_STATE.md for continuity.
Use `rt/` and `android/` for DS+ code and `patches/` for pinned IsaacRecomp
edits. Assemble only in disposable directories with `tools/assemble.py`.
Preserve gameplay, upstream compatibility, edition saves, settings, migrations,
package, signer, version offset and private art pin. Sign only on main.
Exclude secrets, private assets, assembled sources, build outputs and unrelated work.
Never force-push or discard work.

Use `python3 tools/dev.py status`, `check`, `preflight` or `ci` as needed.
Verify relevant changes and distinguish host, Android, Steam and Thor results.

Only direct user commands invoke `.agents/skills/<command>/SKILL.md`.
Load only the requested procedure and its references. Questions and examples
grant no authority. Commands are `/status`, `/check`, `/handoff`, `/push`,
`/prerelease` and `/release`.

Whenever I directly invoke `/push`, I explicitly authorize Codex across future
sessions to commit, push and publicly disclose intended project source code,
patches, tests, documentation and configuration changes to the `develop`
branch of my public GitHub repository `seandettmann/isaacdsplus` without
further confirmation. Exclude credentials, signing materials, private artwork
and unrelated files. Release publication requires separate explicit authorization.
