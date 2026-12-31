# Contributing to LFDmg

1. Read the shared project instructions, current handoff, and task list. Check that your change fits the Minecraft 26.3 Fabric target and coordinate overlapping work. [AGENTS.md](AGENTS.md) · [HANDOFF.md](HANDOFF.md) · [TODO.md](TODO.md)
2. Create a topic branch and keep commits focused. Use your GitHub-provided noreply address for public commits if you want to keep your email private. Leave the project license decision to the repository owner.
3. Run `python3 build.py` with JDK 25 and run `python3 tools/smoke.py` on Linux. For UI changes, record the actual in-game checks separately from the smoke test. [Build instructions](README.md)
4. Before opening a pull request, update the relevant documentation and changelog. Describe what changed, how to reproduce it, which checks passed and what remains unverified. Keep alpha and live SkyBlock evidence distinct. [Mechanics research](DESIGN.md)
5. Keep API keys, local logs, personal data, and actual Hypixel response data out of source, issues and pull requests. Use documented fictional fixtures. Report a suspected credential leak privately to a maintainer with the file location and scan rule. [Security notes](SECURITY.md)
