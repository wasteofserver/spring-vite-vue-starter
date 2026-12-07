/*
Controls the expand / contract of the left sidebar
 */
document.querySelectorAll('[data-sidebar-toggle]').forEach((button) => {
    button.addEventListener('click', () => {
        const sidebar = button.closest('[data-sidebar]');
        const isCollapsed = sidebar.dataset.collapsed !== 'true';
        const label = isCollapsed ? 'Expand navigation' : 'Collapse navigation';

        sidebar.dataset.collapsed = String(isCollapsed);
        button.setAttribute('aria-expanded', String(!isCollapsed));
        button.setAttribute('aria-label', label);
        button.querySelector('.visually-hidden').textContent = label;
    });
});
