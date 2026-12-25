# For mod authors

ScienceCore is not released, so its API can still change. The full page is
[docs/api.md](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/main/docs/api.md).

## Materials

Link your items in your mod's `setup()`:

```java
MaterialsApi materials = ScienceCoreApi.get().materials();
materials.addItem("mymod", 0, "MyMod_Iron_Dust", "sciencecore:iron", "dust");
Optional<MaterialValue> density = materials.value("sciencecore:iron", "sciencecore:density"); // in g/cm3
```

- A recipe asks for a linked item with the tag `Material=sciencecore:iron/dust`.
- An unknown value is an empty `Optional`, never 0. Decide what your mod does then.
- When you act because a player asked, use `actingFor(player)` first, so that only admins can change the server's
  values.

The ids are on [Materials](Materials).

## Calculations

Heat, gases, gravity, orbits, light and radiation, with a source for every formula. See [Calculations](Calculations).
