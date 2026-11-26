/**
 * Character option configuration. Groups and relationships are supplied by
 * the Game Designer; no ruleset-specific choices or restrictions are inferred.
 */
(() => {
    'use strict';
    const form = document.getElementById('characterOptionForm');
    if (!form) return;
    const make = (tag, className, text) => {
        const element = document.createElement(tag);
        if (className) element.className = className;
        if (text != null) element.textContent = text;
        return element;
    };

    const tabs = [...form.querySelectorAll('.rpgm-character-config-tab')];
    const panels = [...form.querySelectorAll('.rpgm-character-config-term')];
    tabs.forEach((tab, index) => tab.addEventListener('click', () => {
        tabs.forEach((item, current) => {
            const active = current === index;
            item.classList.toggle('active', active);
            item.setAttribute('aria-selected', String(active));
            panels[current].hidden = !active;
            panels[current].classList.toggle('active', active);
        });
    }));

    const getChildren = (group, allGroups) =>
        [...allGroups.values()].filter(candidate => candidate.parentId === group.id);

    // A classification-only group has no selectable values of its own.
    const availableChoices = (group, allGroups, visited = new Set()) => {
        if (visited.has(group.id)) return [];
        visited.add(group.id);
        if (group.values.length) return group.values.map(value => ({ ...value, classification: '' }));
        return getChildren(group, allGroups).flatMap(child => {
            if (child.values.length) return child.values.map(value => ({ ...value, classification: child.name }));
            return availableChoices(child, allGroups, new Set(visited));
        });
    };

    const activeSelections = new Set();

    panels.forEach(panel => {
        const groups = new Map();
        panel.querySelectorAll('.rpgm-character-config-source-group').forEach(source => {
            groups.set(source.dataset.groupId, {
                id: source.dataset.groupId,
                parentId: source.dataset.parentGroupId || '',
                name: source.dataset.groupName,
                multiple: source.dataset.multiple === 'true',
                description: source.querySelector('.rpgm-character-config-source-description')?.textContent?.trim() || '',
                values: [...source.querySelectorAll('.rpgm-character-config-source-value')].map(node => ({
                    id: node.dataset.valueId,
                    name: node.dataset.valueName,
                    parentValueId: node.dataset.parentValueId || '',
                    selected: node.dataset.selected === 'true',
                    description: node.querySelector('span')?.textContent?.trim() || ''
                }))
            });
        });
        const target = panel.querySelector('.rpgm-character-config-controls');
        if (!target) return;
        const roots = [...groups.values()].filter(group => !group.parentId || !groups.has(group.parentId));
        const renderGroup = (group, mount, allowedParentIds = null, lineage = new Set()) => {
            if (lineage.has(group.id)) return;
            const visited = new Set(lineage);
            visited.add(group.id);
            const choices = availableChoices(group, groups).filter(value =>
                !value.parentValueId || (allowedParentIds !== null && allowedParentIds.has(value.parentValueId)));
            if (!choices.length && !group.values.length && !getChildren(group, groups).length) return;

            // Classification groups are navigation, not additional selections.
            if (!group.values.length && getChildren(group, groups).length && !choices.length) {
                getChildren(group, groups).forEach(child => renderGroup(child, mount, allowedParentIds, visited));
                return;
            }

            const children = getChildren(group, groups).filter(child => child.values.length);
            const section = make('section', 'rpgm-character-config-repeat-section');
            const termHeading = panel.querySelector('h2')?.textContent?.trim().toLowerCase();
            if (group.name.toLowerCase() !== termHeading) {
                section.appendChild(make('h3', 'rpgm-character-config-repeat-heading', group.name));
            }
            const rows = make('div', 'rpgm-character-config-repeat-rows');
            section.appendChild(rows);
            const add = make('button', 'rpgm-character-config-add', `+ Add another ${group.name}`);
            add.type = 'button';
            if (group.multiple) section.appendChild(add);
            mount.appendChild(section);

            const selections = new Map(); // A row owns its descendant controls.
            const refreshDisabled = () => {
                const selectedIds = new Set([...selections.values()].filter(Boolean));
                rows.querySelectorAll('select[data-choice-group]').forEach(select => {
                    if (select.dataset.choiceGroup !== group.id) return;
                    [...select.options].forEach(option => {
                        if (!option.value) return;
                        option.disabled = option.value !== select.value && selectedIds.has(option.value);
                    });
                });
                if (group.multiple) add.hidden = selectedIds.size >= choices.length;
            };
            let serial = 0;
            const addRow = (initialId = '') => {
                const key = ++serial;
                const row = make('div', 'rpgm-character-config-repeat-row');
                const paired = make('div', 'rpgm-character-config-repeat-pair');
                const parentPanel = make('div', 'rpgm-character-config-repeat-card');
                const heading = make('label', '', group.name);
                const select = make('select', 'rpgm-character-config-select');
                select.dataset.choiceGroup = group.id;
                select.setAttribute('aria-label', group.name);
                select.appendChild(new Option('No selection', ''));
                let bucket = select;
                let classification = '';
                choices.forEach(value => {
                    if (value.classification !== classification) {
                        classification = value.classification;
                        bucket = classification ? make('optgroup') : select;
                        if (classification) { bucket.label = classification; select.appendChild(bucket); }
                    }
                    bucket.appendChild(new Option(value.name, value.id));
                });
                const description = make('div', 'rpgm-character-config-description rpgm-character-config-compact-description');
                const childrenMount = make('div', 'rpgm-character-config-repeat-children');
                const rowActions = make('div', 'rpgm-character-config-repeat-actions');
                const remove = make('button', 'rpgm-character-config-remove', 'Remove');
                remove.type = 'button';
                remove.setAttribute('aria-label', `Remove ${group.name} selection`);
                if (!group.multiple) remove.hidden = true;
                rowActions.appendChild(remove);
                parentPanel.append(heading, select, description, rowActions);
                paired.append(parentPanel, childrenMount);
                row.appendChild(paired);
                rows.appendChild(row);
                selections.set(key, '');

                const update = () => {
                    const selected = choices.find(choice => choice.id === select.value);
                    selections.set(key, select.value);
                    description.textContent = selected ? (selected.description || selected.name) : 'Select an option to view its description.';
                    childrenMount.replaceChildren();
                    if (selected) {
                        const descendantParentIds = new Set([selected.id]);
                        children.forEach(child => renderGroup(child, childrenMount, descendantParentIds, visited));
                    }
                    refreshDisabled();
                };
                select.addEventListener('change', update);
                remove.addEventListener('click', () => {
                    selections.delete(key);
                    row.remove();
                    refreshDisabled();
                });
                if (initialId) select.value = initialId;
                update();
                return row;
            };

            // Restore each saved selection to its own row with its own child control.
            const saved = choices.filter(choice => choice.selected).map(choice => choice.id);
            if (group.multiple) {
                if (saved.length) saved.forEach(id => addRow(id));
                else addRow();
                add.addEventListener('click', () => {
                    const row = addRow();
                    row.querySelector('select')?.focus();
                });
            } else {
                addRow(saved[0] || '');
            }
            refreshDisabled();
            if (group.description) section.appendChild(make('p', 'rpgm-character-config-group-description', group.description));

            // A group may have children without a selectable parent value.
            // They have already been flattened as classification choices.
        };
        roots.forEach(group => renderGroup(group, target));
        if (!target.children.length) {
            target.appendChild(make('p', 'rpgm-character-config-empty', 'No selectable values have been configured for this category.'));
        }
    });

    // Generate the same optionValueIds parameter expected by the existing
    // controller. Only values from active dropdowns are submitted.
    form.addEventListener('submit', () => {
        form.querySelectorAll('input[data-generated-option]').forEach(input => input.remove());
        const values = new Set();
        form.querySelectorAll('.rpgm-character-config-repeat-row select').forEach(select => {
            if (!select.value || values.has(select.value)) return;
            values.add(select.value);
            const input = make('input');
            input.type = 'hidden';
            input.name = 'optionValueIds';
            input.value = select.value;
            input.dataset.generatedOption = 'true';
            form.appendChild(input);
        });
    });
})();
