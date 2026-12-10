import '../css/tables.css';

/**
 * Add .sortable to a table and data-sort to a th and table col becomes sortable
 */
document.querySelectorAll('table.sortable').forEach(table => {
    console.log("found one: " + table.localName);
    const collator = new Intl.Collator(undefined, {numeric: true, sensitivity: 'base'});

    const sortBy = th => {
        const index = th.cellIndex;
        const asc = th.getAttribute('aria-sort') !== 'ascending';
        const tbody = table.tBodies[0];
        const value = row => row.cells[index].dataset.value ?? row.cells[index].textContent.trim();

        const rows = [...tbody.rows].sort((a, b) =>
            asc ? collator.compare(value(a), value(b)) : collator.compare(value(b), value(a)));
        tbody.append(...rows);

        table.querySelectorAll('th[aria-sort]').forEach(h => h.removeAttribute('aria-sort'));
        th.setAttribute('aria-sort', asc ? 'ascending' : 'descending');
    };

    table.querySelectorAll('thead th[data-sort]').forEach(th => {
        th.tabIndex = 0;
        th.addEventListener('click', () => sortBy(th));
        th.addEventListener('keydown', e => {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                sortBy(th);
            }
        });
    });
});
