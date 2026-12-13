import {describe, expect, test} from 'bun:test';
import {readFileSync} from 'node:fs';
import {runInNewContext} from 'node:vm';

const template = readFileSync('src/main/java/com/castro/castro_modulith/system/templates/reboot.html', 'utf8');
const script = template.match(/<script>([\s\S]*?)<\/script>/)[1];

function page(url = 'http://localhost/system/reboot') {
    const timers = [];
    const calls = [];
    const responses = [];
    const elements = {
        '#uptime': {dataset: {seconds: '100'}},
        '#started-at': {dataset: {startedAt: 'original'}},
        '#reboot-success': {hidden: true},
        '#reboot-status': {hidden: true},
        '#reboot-button': {},
        '#reboot-form': {action: 'http://localhost/system/reboot', addEventListener(type, handler) { this.submit = handler; }}
    };
    const window = {
        location: {href: url, replace(value) { this.replaced = String(value); }},
        history: {replaceState(state, title, value) { this.url = String(value); }},
        confirm: () => true,
        setTimeout: fn => timers.push(fn)
    };
    const document = {querySelector: selector => elements[selector], querySelectorAll: () => []};
    class DOMParser {
        parseFromString(startedAt) {
            return {querySelector: () => startedAt ? {dataset: {startedAt}} : null};
        }
    }
    const fetch = async (...args) => {
        calls.push(args);
        const response = responses.shift();
        if (response instanceof Error) throw response;
        return response;
    };
    runInNewContext(script, {window, document, fetch, DOMParser, URL, FormData: class {}});
    return {window, elements, timers, calls, responses};
}

const response = (status, body = '') => ({ok: status >= 200 && status < 300, status, redirected: false, text: async () => body});

describe('reboot page', () => {
    test('waits through downtime and the old instance before refreshing on restart', async () => {
        const p = page();
        p.responses.push(response(202), new Error('offline'), response(200, 'original'), response(200, 'new'));
        let prevented = false;
        await p.elements['#reboot-form'].submit({currentTarget: p.elements['#reboot-form'], preventDefault() { prevented = true; }});
        expect(prevented).toBe(true);
        expect(p.elements['#reboot-button'].disabled).toBe(true);
        expect(p.calls[0][1].method).toBe('POST');
        expect(p.elements['#reboot-status'].hidden).toBe(false);
        await p.timers.shift()();
        await p.timers.shift()();
        expect(p.window.location.replaced).toBeUndefined();
        await p.timers.shift()();
        expect(p.window.location.replaced).toBe('http://localhost/system/reboot?rebooted=1');
    });

    test('shows success after refresh and removes the marker', () => {
        const p = page('http://localhost/system/reboot?rebooted=1');
        expect(p.elements['#reboot-success'].hidden).toBe(false);
        expect(p.window.history.url).toBe('http://localhost/system/reboot');
    });

    test('allows retry when the request is rejected', async () => {
        const p = page();
        p.responses.push(response(403));
        await p.elements['#reboot-form'].submit({currentTarget: p.elements['#reboot-form'], preventDefault() {}});
        expect(p.elements['#reboot-button'].disabled).toBe(false);
        expect(p.elements['#reboot-status'].textContent).toContain('failed');
        expect(p.timers).toHaveLength(0);
    });
});