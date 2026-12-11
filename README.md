# Create 6 — Fabric 1.21.1

![Create](.idea/icon.png)

Create adds mechanical components, moving contraptions and tools for building and automation.
This fork targets Minecraft 1.21.1 / Fabric and is based on the `mc1.21.1/fabric/dev`
branch of [Fabricators of Create](https://github.com/Fabricators-of-Create/Create).
The original mod is developed by [Creators of Create](https://github.com/Creators-of-Create/Create).
Blockfield maintains the changes in this repository.

## Build and checks

Requires JDK 21 (`JAVA_HOME`), Python 3.12+, Node.js 22 and Just 1.57.0.
Tools are cached inside the project; the commands work on Linux and Windows.

```sh
just setup
just check
just build
```

`just format` applies formatting. The mod JAR is written to `build/libs/`.

`just test` runs the JVM regression checks; `just check` and `just build` also run Java compiler lint.
CI verifies lint and formatting in Code standards, and JVM lint, regression checks and headless GameTests in Build.
Run `./gradlew runGametestServer` to execute the existing processing, contraption, fluid and item scenarios;
reports and its isolated test world are written under `build/`.

## Releases

After committing to `main`, run `scripts/bump-fork.sh create` from
[blockfield-client](https://github.com/Blockfield/blockfield-client). It creates a
`bfN` tag, waits for the build and pins the released JAR. Passing an existing `bfN`
as the second argument only updates the pin. Do not change the mod version by hand.
Shared mods also need the corresponding server pin and a coordinated server/client release.

## Upstream documentation

- [Modrinth](https://modrinth.com/mod/create-fabric) and [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-fabric)
- [Fabric addon template](https://github.com/Fabricators-of-Create/create-fabric-addon-template)
- [Multiloader addon template](https://github.com/Fabricators-of-Create/create-multiloader-addon-template)

## License

Create's code and original Blockfield additions, including the copycat shape implementations and their tests, are licensed under [MIT](LICENSE).

The Create Team reserves all rights to the upstream Create assets, including those shipped under the `create` namespace in `src/main/resources/assets/` and `src/generated/resources/assets/`. See the [upstream Create Fabric license notice](https://github.com/Fabricators-of-Create/Create/blob/4c3fe779d135d592548e4cb09da04d742d2637b7/LICENSE.md).

The wide-gauge track assets in `src/main/resources/assets/railways/` contain work by [Layers of Railways](https://github.com/Layers-of-Railways/Railway/tree/1.20/dev), whose upstream project distributes its work under the [GNU LGPL v3](https://github.com/Layers-of-Railways/Railway/blob/1.20/dev/LICENSE). The respective authors retain copyright.

The repository's MIT license does not cover these upstream assets. The fork includes them solely to build and run the mod.

### Milk Lib

[`libs/milk-lib-1.1.0-patch+1.21.1.jar`](libs/milk-lib-1.1.0-patch%2B1.21.1.jar) is a vendored build of [Mr. George's Milk Lib port](https://github.com/Mr-George-star/Milk-Lib). Its [MIT license and copyright notice](libs/LICENSE_milk-lib) are reproduced from the JAR.
