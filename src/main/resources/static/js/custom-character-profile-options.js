/**
 * Character Profile — display selected options by System Term and pair
 * dependent child values with their selected parent, without modifying data.
 */
(() => {
    'use strict';
    const root = document.getElementById('characterProfileOptionSummary');
    if (!root) return;
    const target = root.querySelector('.rpgm-character-profile-options-rendered');
    const data = [...root.querySelectorAll('.rpgm-character-profile-option-selection')].map(node => ({
        termId: node.dataset.termId,
        termName: node.dataset.termName,
        termPlural: node.dataset.termPlural,
        groupId: node.dataset.groupId,
        groupName: node.dataset.groupName,
        parentGroupId: node.dataset.parentGroupId,
        valueId: node.dataset.valueId,
        parentValueId: node.dataset.parentValueId,
        valueName: node.dataset.valueName
    }));
    const make = (tag, className, value) => {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (value != null) node.textContent = value;
        return node;
    };
    const terms = new Map();
    data.forEach(item => {
        if (!terms.has(item.termId)) terms.set(item.termId, { name: item.termName, plural: item.termPlural, items: [] });
        terms.get(item.termId).items.push(item);
    });
    terms.forEach(term => {
        const section = make('section', 'rpgm-character-profile-option-term');
        const byId = new Map(term.items.map(item => [item.valueId, item]));
        // Count independent selections, not dependent descendants. One Cleric
        // with Life Domain is one Class; Cleric plus Wizard is two Classes.
        const independentCount = term.items.filter(item =>
            !item.parentValueId || !byId.has(item.parentValueId)).length;
        const heading = independentCount > 1 && term.plural?.trim()
            ? term.plural
            : term.name;
        section.appendChild(make('h3', '', heading));
        const pairs = make('div', 'rpgm-character-profile-option-pairs');
        const shown = new Set();
        const part = item => {
            const el = make('div', 'rpgm-character-profile-option-part');
            el.appendChild(make('small', '', item.groupName));
            el.appendChild(make('strong', '', item.valueName));
            return el;
        };
        term.items.forEach(item => {
            if (shown.has(item.valueId)) return;
            if (item.parentValueId && byId.has(item.parentValueId)) return;
            const row = make('div', 'rpgm-character-profile-option-pair');
            row.appendChild(part(item));
            shown.add(item.valueId);
            let parent = item;
            const seen = new Set([item.valueId]);
            while (true) {
                const child = term.items.find(x => x.parentValueId === parent.valueId && !shown.has(x.valueId) && !seen.has(x.valueId));
                if (!child) break;
                row.appendChild(make('span', 'rpgm-character-profile-option-arrow', '›'));
                row.appendChild(part(child));
                shown.add(child.valueId);
                seen.add(child.valueId);
                parent = child;
            }
            pairs.appendChild(row);
        });
        term.items.filter(item => !shown.has(item.valueId)).forEach(item => {
            const row = make('div', 'rpgm-character-profile-option-pair');
            row.appendChild(part(item));
            pairs.appendChild(row);
        });
        section.appendChild(pairs);
        target.appendChild(section);
    });
})();
