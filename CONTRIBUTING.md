# Contributing to LFDmg

1. Check that your change fits the Minecraft 26.3 Fabric target. For larger changes, open an issue first to avoid overlapping work.
2. Create a topic branch and keep commits focused. Use your GitHub-provided noreply address if you want to keep your email private.
3. Run `python3 build.py` with JDK 25, and `python3 tools/smoke.py` on Linux. For UI changes, also say what you checked in the game. [Build instructions](README.md#build-and-verify)
4. In the pull request, describe what changed, which checks passed and what remains unverified. Back up mechanics changes with a source, and keep alpha and live SkyBlock evidence distinct.
5. Keep API keys, logs, personal data and real Hypixel responses out of source, issues and pull requests. Use fictional fixtures. Report a suspected credential leak privately to a maintainer.
6. Gameplay automation, packet modification, hidden connections and remote code execution are not accepted.
