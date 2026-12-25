# Changelog

## Unreleased

### Added

- The base of ScienceCore: mod identity, runtime, public API entry point (`ScienceCoreApi`), build and release workflows.
- ControlCore 0.27.0 or newer is required.
- The materials that all mods share, moved here from ControlCore: 118 elements and 7 more materials with their values,
  items and liquids. In the API (`ScienceCoreApi.materials()`), on a page in ControlCore's hub and as `/sc-material`
  commands, in English, Portuguese and Spanish.
- Every change an admin makes to a material is in ControlCore's History. It cannot be undone from there yet.
- Science calculations for other mods (`ScienceCoreApi.calculations()`): constants, units, heat, gases, gravity, orbits
  and light. They work without a server, name the source of each formula and refuse impossible input.
