ServerEvents.recipes(event => {
    event.custom({
        type: 'arcdriller:assembly',
        category: 'part',
        ingredients: [{ ingredient: 'minecraft:dirt', count: 1 }],
        result: { id: 'arctools:arc_tool_head' }
    }).id('arctest:' + ArcTools.events()[0])
})
