# Scripting

With [ModJS](https://github.com/ItMeCasey/ModJS) installed, startup and server scripts have a global named `ArcTools`. Without
ModJS the mod works the same.

```js
ArcTools.events()                      // ['vein', 'timber', 'area', 'harvest', 'grapple', 'lantern']
ArcTools.on('timber', e => console.log(e.player + ' felled ' + e.count + ' logs'))
ArcTools.heldTool('Steve')             // {id, augments, energy, capacity, cost, color}, or null
ArcTools.clearListeners()
```

A listener gets `{event, player, count}`. `count` is the extra blocks broken for `vein`, `timber` and `area`, the crops for
`harvest`, the distance for `grapple`, and 1 for `lantern`. An error in a listener is logged and the game goes on.

## Recipes

Every recipe is an `arcdriller:assembly` datapack recipe in `data/arctools/recipe/assembly/`, so datapacks, ModJS
(`ServerEvents.recipes`) and KubeJS can add, change and remove them.

## KubeJS

When KubeJS is installed, the mod writes `kubejs/startup_scripts/arctools.js` once, which puts the same object in
`global.ArcTools`. There is no KubeJS build for 26.3 yet, so this is compiled but has not been run.
