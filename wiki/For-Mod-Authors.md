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

## Radiation

```java
RadiationApi radiation = ScienceCoreApi.get().radiation();
radiation.registerItem("mymod", 0, "MyMod_Rod", Emission.game(Emission.GAMMA, 0.3)); // Gy per hour at 1 block
Result<Void> given = radiation.add("mymod", player, 0.5); // Gy, all at once
Optional<Double> place = radiation.placeRate(player); // real mSv per day; empty is unknown, not 0
```

- What you register reaches players by itself, whether it is carried, on the ground or in a container. For a block or a
  machine use `placeSource`.
- Your mod can also say how strong the radiation of a place is, what a suit stops and how a body stands up to it. See the
  full page.
- What a dose does to a player is on [Radiation](Radiation).

## Calculations

Heat, gases, gravity, orbits, light and radiation, with a source for every formula. See [Calculations](Calculations).
