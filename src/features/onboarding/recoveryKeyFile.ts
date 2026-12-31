import {decodeRecoveryKey} from "../../crypto/recovery.ts";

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