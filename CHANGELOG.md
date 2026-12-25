# Changelog

## Unreleased

### Added

- The base of ScienceCore: mod identity, runtime, public API entry point (`ScienceCoreApi`), build and release workflows.
- ControlCore 0.27.0 or newer is required.
- The materials that all mods share, moved here from ControlCore: 118 elements and 7 more materials with their values,
  items and liquids. In the API (`ScienceCoreApi.materials()`), on a page in ControlCore's hub and as `/sc-material`
  commands, in English, Portuguese and Spanish.
- Values for water, and a density range for lava, from the U.S. Geological Survey. Bronze stays unknown, because its
  values depend on the alloy.
- Every change an admin makes to a material is in ControlCore's History. It cannot be undone from there yet.
- Science calculations for other mods (`ScienceCoreApi.calculations()`): constants, units, heat, gases, gravity, orbits
  and light. They work without a server, name the source of each formula (published, or plain geometry
  for how discs in the sky look and cover each other) and refuse impossible input.
- Every command has a control on a screen (`docs/commands.md`). An admin can also take back the choice of an item whose mod
  is gone, on the material's card.
- A wiki for server owners, players and mod authors, kept in step with the code by tests.
