/*
Controls the expand / contract of the left sidebar
 */
const sidebarCollapsedStorageKey = 'app-sidebar-collapsed';

document.querySelectorAll('[data-sidebar]').forEach((sidebar) => {
    const button = sidebar.querySelector('[data-sidebar-toggle]');
    if (!button) {
        return;
    }

    const savedState = localStorage.getItem(sidebarCollapsedStorageKey);
    const initiallyCollapsed = savedState === null
        ? sidebar.dataset.collapsed === 'true'
        : savedState === 'true';

    const setCollapsed = (isCollapsed) => {
        const label = isCollapsed ? 'Expand navigation' : 'Collapse navigation';

        sidebar.dataset.collapsed = String(isCollapsed);
        document.documentElement.dataset.sidebarCollapsed = String(isCollapsed);
        button.setAttribute('aria-expanded', String(!isCollapsed));
        button.setAttribute('aria-label', label);
        button.querySelector('.visually-hidden').textContent = label;
    };

    setCollapsed(initiallyCollapsed);

    button.addEventListener('click', () => {
        const isCollapsed = sidebar.dataset.collapsed !== 'true';
        setCollapsed(isCollapsed);
        localStorage.setItem(sidebarCollapsedStorageKey, String(isCollapsed));
    });
});
