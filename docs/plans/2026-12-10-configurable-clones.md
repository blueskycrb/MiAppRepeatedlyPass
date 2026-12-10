# Configurable clone limit design and implementation plan

**Goal:** Let the user choose a global per-app clone limit, without renumbering or deleting existing instances.
**Architecture:** Keep Android native CLONE profiles and protected registry/RPC. Store `config.max_clones` in the existing registry; default 3, range 1..100 (IDs 999..900). Use one pure-Java policy for UI, CLI, allocation and framework quota. Existing owned profiles remain routable and manageable after lowering the limit. Never create profiles just because the limit changes.
**Tech stack:** Java 17, libxposed API 102, Android SDK 37, ARM64 C++17, Python unittest, GitHub Actions.

## Alternatives
- Increase a hard-coded constant: inadequate because allocation, native titles and UI still impose separate limits.
- Configurable native profiles (chosen): preserves signatures and existing data; bounded to the project's reserved ID range.
- Repackage APKs: different architecture/signatures; not requested.

## Implementation and verification
1. Add failing host policy regressions for 1..100, gaps, stable IDs, corrupt settings and safe lowering.
2. Implement shared policy, protected live settings RPC, root CLI and native settings UI. Preserve ownership, serial-number and caller checks.
3. Replace native one-character suffixes with full decimal labels; extend host C++ regressions across 10/100/101 and unowned IDs.
4. Document count semantics, resource risks, custom signing and temporary-root limitations. Mark the fork as experimental and untested on K100PM.
5. Run host tests, build and package verification in the user's existing fork, on an independent branch, using a new fork-specific signing key stored only in ignored local storage and GitHub Secrets.
6. Download verified ZIP and APK, record checksums. Do not install, reboot, create users or change phone settings.

## Constraints
- 100 is address capacity, not a promise that 100 active profiles work on a device; recommend starting with a small increase.
- Supported upstream environment is HyperOS 4 / Android 17 with API 102 and native system library mounting. No phone detected at task start, so no device certification is possible.
- User explicitly chose configurable count and authorized an independent public-fork branch and Actions build. No main-branch release or upstream PR.
