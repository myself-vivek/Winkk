import { decodeRecoveryKey } from '../../crypto/recovery.ts';

const MAX_RECOVERY_KEY_FILE_BYTES = 1024;

export function buildRecoveryKeyFilename(date: Date = new Date()): string {
    const dateStamp = date.toISOString().slice(0, 10);
    return `winkk-recovery-key-${dateStamp}.key`;
}

export function downloadRecoveryKeyFile(recoveryKey: string): string {
    const normalized = recoveryKey.trim();

    const decoded = decodeRecoveryKey(normalized);
    decoded.fill(0);

    const filename = buildRecoveryKeyFilename();
    const blob = new Blob([normalized], { type: 'application/octet-stream' });
    const url = URL.createObjectURL(blob);

    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    link.rel = 'noopener';

    try {
        document.body.appendChild(link);
        link.click();
    } finally {
        link.remove();
        // Delay revocation so browsers finish initiating the download
        setTimeout(() => {
            URL.revokeObjectURL(url);
        }, 1_000);
    }

    return filename;
}

export async function readRecoveryKeyFile(file: File): Promise<string> {
    if (file.size === 0 || file.size > MAX_RECOVERY_KEY_FILE_BYTES) {
        throw new Error('Selected file is not a valid Winkk Recovery Key file.');
    }

    const content = (await file.text()).trim();
    const decoded = decodeRecoveryKey(content);
    decoded.fill(0);
    return content;
}