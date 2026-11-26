/** Read-only Character Statistics, organized by Game Designer terminology and order. */
(() => {
    'use strict';
    const root = document.getElementById('characterProfileStatSummary');
    if (!root) return;
    const target = root.querySelector('.rpgm-character-profile-stats-rendered');
    const create = (tag, cls, text) => {
        const element = document.createElement(tag);
        if (cls) element.className = cls;
        if (text != null) element.textContent = text;
        return element;
    };
    const number = value => Number.isFinite(Number(value)) ? Number(value) : 0;
    const compare = (a, b) => number(a.order) - number(b.order) || a.name.localeCompare(b.name);
    const terms = new Map();
    root.querySelectorAll('.rpgm-character-profile-stat-source').forEach(source => {
        const data = source.dataset;
        if (!terms.has(data.termId)) terms.set(data.termId, {
            name:data.termName, order:data.termOrder, stats:[]
        });
        terms.get(data.termId).stats.push({
            id:data.statId, parentId:data.parentId, name:data.statName,
            abbr:data.statAbbr, value:data.statValue, order:data.statOrder
        });
    });
    [...terms.values()].sort(compare).forEach(term => {
        const section = create('section', 'rpgm-character-profile-stat-term');
        section.appendChild(create('h3', '', term.name));
        const grid = create('div', 'rpgm-character-profile-stat-grid');
        const indexed = new Map(term.stats.map(stat => [stat.id, stat]));
        const children = new Map();
        term.stats.forEach(stat => {
            if (stat.parentId && indexed.has(stat.parentId) && stat.parentId !== stat.id) {
                if (!children.has(stat.parentId)) children.set(stat.parentId, []);
                children.get(stat.parentId).push(stat);
            }
        });
        const draw = (stat, visited = new Set()) => {
            const card = create('div', 'rpgm-character-profile-stat-card');
            const title = create('div', 'rpgm-character-profile-stat-card-title');
            title.appendChild(create('span', '', stat.name));
            if (stat.abbr) title.appendChild(create('small', '', stat.abbr));
            card.appendChild(title);
            // A saved zero is a real value and must remain visible.
            card.appendChild(create('strong', 'rpgm-character-profile-stat-value', stat.value));
            const next = new Set(visited);
            next.add(stat.id);
            const dependent = (children.get(stat.id) || []).filter(child => !next.has(child.id)).sort(compare);
            if (dependent.length) {
                const subgrid = create('div', 'rpgm-character-profile-stat-children');
                dependent.forEach(child => subgrid.appendChild(draw(child, next)));
                card.appendChild(subgrid);
            }
            return card;
        };
        term.stats.filter(stat => !stat.parentId || !indexed.has(stat.parentId) || stat.parentId === stat.id)
            .sort(compare).forEach(stat => grid.appendChild(draw(stat)));
        // Defensive fallback for malformed cyclic relationships.
        if (!grid.children.length) term.stats.sort(compare).forEach(stat => grid.appendChild(draw(stat)));
        section.appendChild(grid);
        if (grid.children.length === 1) section.classList.add('rpgm-character-profile-stat-term-compact');
        target.appendChild(section);
    });
})();
