# Baseline and Fork Provenance

## Repository lineage
The Tele iOS repository is a GitHub fork of **Nagram X Turbo**:
- Fork: [Goyan-Apps/TeleiOS](https://github.com/Goyan-Apps/TeleiOS)
- Parent repository reported by GitHub: [temporaryna/NagramXTurbo](https://github.com/temporaryna/NagramXTurbo)
- Upstream default branch observed: `dev`
- Upstream branch head observed during this audit: `2ab054c7fd180c059cb8d09db0dd46a37addd063`

## Tele iOS snapshot
- Branch: `tele-ios`
- Snapshot commit: `5d84eb578607ce05485dea0bebe2ac15c09b6b76`
- Commit timestamp: `2026-12-12T13:51:13Z`
- Other branch observed: `dev` at `0aad8290dd4fda79b36898cc5190bc7fc0d51b57`

## Important limitation
The snapshot metadata and repository tree were inspected, but a complete, reliable fork-point-to-HEAD patch audit has not yet been established in this document. The current upstream branch head is **not automatically the original fork base**. Therefore this file deliberately does not claim that its SHA is the exact base commit.

To complete an exhaustive delta:
1. Identify the exact common ancestor/fork-point commit between the Tele iOS history and NagramXTurbo.
2. Compare that base against the target Tele iOS branch.
3. Classify every changed path as upstream sync, Tele iOS feature, build/CI, localization, dependency/submodule, or maintenance.
4. Review the actual diff for every feature-bearing file.
5. Record removed/abandoned features separately so they are not accidentally reintroduced.

## Branch policy
The repository currently has `dev` and `tele-ios`; it does not have a branch named `main` in the observed branch list. Confirm the target branch before every documentation or code write.
