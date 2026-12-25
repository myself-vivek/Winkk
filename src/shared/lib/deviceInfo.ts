const TAB_ID_KEY = 'winkk-tab-id';

function clamp(value: string, max = 255):string {
    return value.trim().slice(0,max)
}

function getOrCreateActiveTabId(): string{
    const existing = sessionStorage.getItem(TAB_ID_KEY);
    if (existing) return existing;

    const id = crypto.randomUUID();
    return id;
}

function parseBrowser(ua: string):{name: string, version: string}{
    const rules: Array<[string, RegExp]> = [
        ['Edge', /Edg\/([\d.]+)/],
        ['Opera', /OPR\/([\d.]+)/],
        ['Firefox', /Firefox\/([\d.]+)/],
        ['Chrome', /Chrome\/([\d.]+)/],
        ['Safari', /Version\/([\d.]+).*Safari/],
    ];

    for(const [name, regex] of rules) {
        const match = ua.match(regex);
        if(match?.[1]){
            return {name, version: match[1]};
        }
    }
    return {name: 'Unknown', version: '0'};
}

function parseOS(ua: string): { name: string; version: string } {
    const win = ua.match(/Windows NT ([\d.]+)/);
    if (win?.[1]) return { name: 'Windows', version: win[1] };

    const android = ua.match(/Android ([\d.]+)/);
    if (android?.[1]) return { name: 'Android', version: android[1] };

    const ios = ua.match(/OS ([\d_]+) like Mac OS X/);
    if (ios?.[1]) return { name: 'iOS', version: ios[1].replaceAll('_', '.') };

    const mac = ua.match(/Mac OS X ([\d_]+)/);
    if (mac?.[1]) return { name: 'macOS', version: mac[1].replaceAll('_', '.') };

    if (/Linux/i.test(ua)) return { name: 'Linux', version: 'unknown' };

    return { name: 'Unknown', version: 'unknown' };
}

export interface DetectedClientInfo {
    deviceName: string;
    platform: 'web';
    sessionInfoRequest: {
        activeTabId: string;
        browserName: string;
        browserVersion: string;
        osName: string;
        osVersion: string;
    };
}

export function getDetectedClientInfo(): DetectedClientInfo {
    const ua = navigator.userAgent;
    const browser = parseBrowser(ua);
    const os = parseOS(ua);

    return {
        deviceName: clamp(`${browser.name} on ${os.name}`),
        platform: 'web',
        sessionInfoRequest: {
            activeTabId: clamp(getOrCreateActiveTabId()),
            browserName: clamp(browser.name),
            browserVersion: clamp(browser.version),
            osName: clamp(os.name),
            osVersion: clamp(os.version),
        },
    };
}