import './logs.css';

const content = document.querySelector('#logs-content');
const status = document.querySelector('#logs-status');
const refreshButton = document.querySelector('#logs-refresh');
const pauseButton = document.querySelector('#logs-pause');

let paused = false;
let inFlight = false;

async function refreshLogs() {
    if (inFlight) return;
    inFlight = true;
    try {
        const response = await fetch('/system/logs/content', {cache: 'no-store'});
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const text = await response.text();
        content.textContent = text;
        status.textContent = paused ? 'Auto-refresh paused.' : 'Logs updated. Auto-refresh is on.';
    } catch (error) {
        status.textContent = `Unable to load logs (${error.message}). ${paused ? 'Auto-refresh is paused.' : 'Will retry automatically.'}`;
    } finally {
        inFlight = false;
    }
}

refreshButton.addEventListener('click', refreshLogs);
pauseButton.addEventListener('click', () => {
    paused = !paused;
    pauseButton.textContent = paused ? 'Resume' : 'Pause';
    pauseButton.setAttribute('aria-pressed', String(paused));
    status.textContent = paused ? 'Auto-refresh paused.' : 'Auto-refresh is on.';
    if (!paused) refreshLogs();
});

refreshLogs();
setInterval(() => {
    if (!paused) refreshLogs();
}, 5000);